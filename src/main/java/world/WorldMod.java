package world;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import world.life.*;
import world.net.WorldPackets;

import java.util.*;
import static net.minecraft.server.command.CommandManager.literal;

public final class WorldMod implements ModInitializer {
    private static final Logger LOG=LoggerFactory.getLogger("World");
    public static final Item PHONE = new Item(new Item.Settings().maxCount(1)){
        @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand){
            ItemStack stack=user.getStackInHand(hand);
            if(user instanceof ServerPlayerEntity player && ServerPlayNetworking.canSend(player,WorldPackets.OpenPhone.ID))
                ServerPlayNetworking.send(player,new WorldPackets.OpenPhone());
            return TypedActionResult.success(stack,world.isClient);
        }
    };
    private LifeStore store;
    private final HousingService housing=new HousingService(()->store);
    private final Fitness fitness=new Fitness();
    private final Workstations workstations=new Workstations(()->store);
    private final Map<UUID,Vec3d> lastPositions=new HashMap<>();
    private final Set<UUID> sleeping=new HashSet<>();
    private int ticks;
    private final Map<UUID,Integer> phoneActiveUntil=new HashMap<>();
    private final Set<UUID> phoneCharging=new HashSet<>();
    @Override public void onInitialize(){
        Registry.register(Registries.ITEM,Identifier.of("world","phone"),PHONE);
        WorldPackets.register();
        housing.register();
        fitness.register();
        workstations.register();
        new Activities(()->store,workstations).register();
        ServerLifecycleEvents.SERVER_STARTED.register(server->{store=new LifeStore(server);ticks=0;lastPositions.clear();sleeping.clear();phoneActiveUntil.clear();phoneCharging.clear();});
        ServerLifecycleEvents.SERVER_STOPPING.register(server->{if(store!=null)store.saveAll();});
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{store=null;lastPositions.clear();sleeping.clear();phoneActiveUntil.clear();phoneCharging.clear();});
        ServerPlayConnectionEvents.JOIN.register((handler,sender,server)-> {
            ServerPlayerEntity p=handler.player;
            if(store==null)return;
            try {
                LifeState s=store.get(p.getUuid());
                if(!s.homeOwned&&!s.housingAttempted)StarterHousing.create(p,s,store,server.getOverworld());
                send(server,p,s);
            }
            catch(IllegalStateException ex){p.sendMessage(Text.literal("Ошибка сохранения World. Исходные данные сохранены."),false);}
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->{
            UUID id=handler.player.getUuid();
            if(store!=null)store.save(id);lastPositions.remove(id);sleeping.remove(id);phoneActiveUntil.remove(id);phoneCharging.remove(id);
        });
        ServerPlayNetworking.registerGlobalReceiver(WorldPackets.Create.ID,(packet,ctx)-> {
            var player=ctx.player();
            var server=ctx.server();
            server.execute(()->create(server,player,packet));
        });
        ServerPlayNetworking.registerGlobalReceiver(WorldPackets.Repay.ID,(packet,ctx)->{
            var player=ctx.player();
            var server=ctx.server();
            server.execute(()->{
                if(store==null||packet.amount()<=0)return;
                LifeState s=store.get(player.getUuid());
                if(!s.configured)return;
                long paid=s.repay(packet.amount());
                if(paid>0){player.sendMessage(Text.literal("Погашено: "+paid+" ₴"),false);store.save(player.getUuid());}
                send(server,player,s);
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(WorldPackets.PhoneUse.ID,(packet,ctx)->{
            var p=ctx.player();
            ctx.server().execute(()->{
                if(store==null||!holdingPhone(p))return;
                phoneActiveUntil.put(p.getUuid(),ticks+40);
                if(packet.charge())phoneCharging.add(p.getUuid());else phoneCharging.remove(p.getUuid());
            });
        });
        ServerPlayNetworking.registerGlobalReceiver(WorldPackets.AppRequest.ID,(packet,ctx)->{
            var p=ctx.player();
            ctx.server().execute(()->{
                int i=packet.index();
                if(store==null||!holdingPhone(p)||i<0||i>=Mobile.TITLE.length)return;
                LifeState s=store.get(p.getUuid());
                if(!s.configured||s.phoneChargeSeconds<=0)return;
                Mobile m=s.mobile;
                String note=switch(packet.action()){
                    case 1->m.toggle(i);
                    case 2->m.expand(s);
                    case 3->{
                        if(!m.has(i))yield "Сначала установи приложение";
                        String review=packet.review().strip();
                        if(review.codePoints().anyMatch(Character::isISOControl))yield "Недопустимые символы";
                        m.reviews[i]=review;
                        yield review.isEmpty()?"Отзыв удалён":"Отзыв сохранён";
                    }
                    default->"";
                };
                if(packet.action()!=0)store.save(p.getUuid());
                send(ctx.server(),p,s);
                ServerPlayNetworking.send(p,new WorldPackets.Catalog(i,m.installed,m.capacity(),note,Objects.toString(m.reviews[i],"")));
            });
        });
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        CommandRegistrationCallback.EVENT.register((dispatcher,registryAccess,environment)->{
            dispatcher.register(literal("world")
                .then(literal("home").executes(ctx->{
                    ServerPlayerEntity p=ctx.getSource().getPlayerOrThrow();
                    if(store==null)return 0;
                    LifeState s=store.get(p.getUuid());
                    if(!s.configured){p.sendMessage(Text.literal("Сначала создай персонажа."),false);return 0;}
                    if(!s.housingAttempted)StarterHousing.create(p,s,store,ctx.getSource().getServer().getOverworld());
                    else if(s.homeOwned)p.sendMessage(Text.literal("Координаты дома: "+s.homeX+" "+s.homeY+" "+s.homeZ),false);
                    else p.sendMessage(Text.literal("У тебя сейчас нет собственного дома."),false);
                    store.save(p.getUuid());send(ctx.getSource().getServer(),p,s);return 1;
                }))
                .then(literal("status").executes(ctx->{
                    ServerPlayerEntity p=ctx.getSource().getPlayerOrThrow();
                    LifeState s=store.get(p.getUuid());
                    p.sendMessage(Text.literal("Энергия: "+s.energy+"/"+s.maxEnergy+" • Скука: "+s.boredom+"/100 • Баланс: "+s.balance()+" ₴ • Долг: "+s.debt+" ₴"),false);
                    return 1;
                })));
        });
        LOG.info("World initialized");
    }
    private void create(MinecraftServer server,ServerPlayerEntity p,WorldPackets.Create packet){
        if(store==null)return;
        LifeState s=store.get(p.getUuid());
        if(s.configured){send(server,p,s);return;}
        String name=packet.name().strip();
        if(name.isEmpty()||name.length()>24||name.codePoints().anyMatch(Character::isISOControl))return;
        if(!packet.sex().equals("male")&&!packet.sex().equals("female"))return;
        if(packet.age()<18||packet.age()>40)return;
        s.configure(name,packet.sex(),packet.age(),gameDay(server));
        // In this build appearance uses the player's existing Minecraft skin.
        s.appearance="skin";
        s.lastTaxWeek=gameDay(server)/7;
        if(!s.starterPhoneGiven){
            ItemStack phone=new ItemStack(PHONE);
            if(!p.getInventory().insertStack(phone)&&!phone.isEmpty())p.dropItem(phone,false);
            s.starterPhoneGiven=true;
        }
        // Save the one-off grant before any heavier world-generation work.
        store.save(p.getUuid());
        if(!s.homeOwned&&!s.housingAttempted)StarterHousing.create(p,s,store,server.getOverworld());
        store.save(p.getUuid());
        send(server,p,s);
        p.sendMessage(Text.literal("Добро пожаловать, "+s.name+"! Открой телефон правой кнопкой мыши."),false);
    }
    private void tick(MinecraftServer server){
        if(store==null)return;
        for(var player:server.getPlayerManager().getPlayerList())fitness.tick(player,store);
        if(++ticks%20!=0)return;
        long day=gameDay(server);
        for(ServerPlayerEntity p:server.getPlayerManager().getPlayerList()){
            try {
                UUID id=p.getUuid();
                LifeState s=store.get(id);
                if(!s.configured){send(server,p,s);continue;}
                Vec3d pos=p.getPos(),old=lastPositions.put(id,pos);
                boolean walking=old!=null&&pos.squaredDistanceTo(old)>0.16&&!p.isSpectator()&&!p.isCreative();
                boolean rest=p.isSleeping();
                if(rest)sleeping.add(id);
                else if(sleeping.remove(id))s.restore(20);
                boolean active=phoneActiveUntil.getOrDefault(id,-1)>=ticks&&holdingPhone(p);
                boolean wantsCharge=active&&phoneCharging.contains(id);
                boolean charging=wantsCharge&&s.homeOwned&&p.getWorld()==server.getOverworld()
                    &&s.inside(p.getBlockX(),p.getBlockY(),p.getBlockZ());
                boolean usingPhone=s.tickPhone(active&&!wantsCharge,charging);
                s.tickSecond(walking,rest||housing.resting(p,walking),usingPhone||workstations.active(p));
                if(s.computer&&!s.deskDelivered){
                    s.migrateComputer();
                    p.giveItemStack(new ItemStack(Workstations.ITEM));
                    s.deskDelivered=true;
                    store.save(id);
                }
                if(!p.isCreative()&&!p.isSpectator()){
                    if(s.energy<=0||s.boredom>=100)p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS,45,0,false,false,true));
                    if(s.energy<=0)p.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA,45,0,false,false,true));
                }
                String report=s.career.advance(s,day);
                if(!report.isEmpty()){p.sendMessage(Text.literal(report),false);store.save(id);}
                long tax=s.accrueTax(day);
                if(tax>0)p.sendMessage(Text.literal("Налог на дом: "+tax+" ₴. Оплата доступна в приложении банка."),false);
                long previous=s.confiscationDay;
                if(s.updateConfiscation(day)){
                    p.setSpawnPoint(server.getOverworld().getRegistryKey(),null,0,false,false);
                    p.sendMessage(Text.literal("Дом конфискован. Долг списан."),false);store.save(id);
                }else if(previous<0&&s.confiscationDay>=0){
                    p.sendMessage(Text.literal("Предупреждение: погаси долг в течение трёх игровых дней."),false);
                }
                send(server,p,s);
            }catch(Exception e){LOG.warn("Could not update character {}",p.getUuid(),e);}
        }
        if(ticks%1200==0)store.saveAll();
    }
    private static boolean holdingPhone(ServerPlayerEntity p){return p.getMainHandStack().isOf(PHONE)||p.getOffHandStack().isOf(PHONE);}
    private static long gameDay(MinecraftServer server){return Math.max(0,server.getOverworld().getTimeOfDay()/24000L);}
    private static int minute(MinecraftServer server){return (int)((Math.floorMod(server.getOverworld().getTimeOfDay(),24000L)*1440L/24000L+360)%1440L);}
    private static void send(MinecraftServer server,ServerPlayerEntity player,LifeState s){
        if(!ServerPlayNetworking.canSend(player,WorldPackets.Status.ID))return;
        ServerPlayNetworking.send(player,new WorldPackets.Status(s.configured,s.name,s.sex,s.age(gameDay(server)),s.energy,s.maxEnergy,s.boredom,s.cash,s.card,s.debt,gameDay(server),minute(server),s.homeOwned,s.homeX,s.homeY,s.homeZ,s.confiscationDay,s.phoneChargeSeconds,s.computer,s.mobile.installed,s.mobile.capacity()));
    }
}

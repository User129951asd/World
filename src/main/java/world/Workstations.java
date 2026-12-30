package world;

import com.google.gson.Gson;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import world.life.*;
import world.net.WorldPackets;
import java.util.*;
import java.util.function.Supplier;
import static net.minecraft.server.command.CommandManager.*;

final class Workstations {
    static final Block DESK=new Block(AbstractBlock.Settings.create().strength(2).nonOpaque());
    static final Item ITEM=new BlockItem(DESK,new Item.Settings().maxCount(1));
    private record Session(BlockPos pos,long expires){}
    private final Map<UUID,Session> sessions=new HashMap<>();
    private final Supplier<LifeStore> store;
    private static final Gson JSON=new Gson();
    Workstations(Supplier<LifeStore> store){this.store=store;}
    void register(){
        Identifier id=Identifier.of("world","workstation");
        Registry.register(Registries.BLOCK,id,DESK);
        Registry.register(Registries.ITEM,id,ITEM);
        ServerLifecycleEvents.SERVER_STOPPED.register(server->sessions.clear());
        ServerPlayConnectionEvents.DISCONNECT.register((h,server)->sessions.remove(h.player.getUuid()));
        UseBlockCallback.EVENT.register((user,world,hand,hit)->{
            if(hand!=Hand.MAIN_HAND||user.isSneaking()||!world.getBlockState(hit.getBlockPos()).isOf(DESK))return ActionResult.PASS;
            if(world.getRegistryKey()!=World.OVERWORLD||user.isSpectator())return ActionResult.PASS;
            if(user instanceof ServerPlayerEntity p){
                sessions.put(p.getUuid(),new Session(hit.getBlockPos().toImmutable(),world.getTime()+60));
                action(p,0);
            }
            return ActionResult.SUCCESS;
        });
        CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("workstation")
            .then(argument("code",IntegerArgumentType.integer(0,60)).executes(ctx->action(ctx.getSource().getPlayerOrThrow(),IntegerArgumentType.getInteger(ctx,"code"))))));
    }
    boolean active(ServerPlayerEntity p){
        Session session=sessions.get(p.getUuid());
        if(session==null||p.isSpectator()||!p.isAlive()||p.getWorld().getRegistryKey()!=World.OVERWORLD)return false;
        BlockPos pos=session.pos();
        return session.expires()>=p.getWorld().getTime()&&p.squaredDistanceTo(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<=36
            &&p.getWorld().getBlockState(pos).isOf(DESK);
    }
    private int action(ServerPlayerEntity p,int code){
        UUID id=p.getUuid();
        if(!active(p))return 0;
        LifeState s=store.get().get(id);
        if(!s.configured)return 0;
        long now=p.getWorld().getTime();
        sessions.put(id,new Session(sessions.get(id).pos(),now+60));
        if(code==1)return 1;
        s.migrateComputer();
        Rig rig=s.rig;
        String message="";
        if(code>=10&&code<34)message=rig.buy(s,code-10,now);
        else if(code>=40&&code<45)message=rig.install(code-40);
        else if(code==50)message=rig.export(s,now);
        else if(code==51){
            if(rig.owned!=0)message="Детали уже куплены";
            else if(!s.debit(12000))message="Недостаточно средств";
            else{rig.starter();s.computer=true;message="ПК собран";}
        }
        if(code!=0)store.get().save(id);
        ServerPlayNetworking.send(p,new WorldPackets.Desktop(JSON.toJson(rig),s.balance(),message,now));
        return 1;
    }
}

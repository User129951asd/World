package world;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.block.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import world.life.*;
import java.util.*;
import java.util.function.Supplier;
import static net.minecraft.server.command.CommandManager.*;

final class HousingService {
    private final Supplier<LifeStore> store;
    private static final Block CHAIR=new Block(AbstractBlock.Settings.create().nonOpaque().strength(1.5f));
    private static final Block TABLE=new Block(AbstractBlock.Settings.create().nonOpaque().strength(1.5f));
    private static final Block LAMP=new Block(AbstractBlock.Settings.create().nonOpaque().strength(1).luminance(s->14));
    private final Map<UUID,BlockPos> rest=new HashMap<>();
    private final Item[] products=new Item[3];
    HousingService(Supplier<LifeStore> store){this.store=store;}
    void register(){
        String[] names={"chair","table","lamp"};
        Block[] blocks={CHAIR,TABLE,LAMP};
        for(int i=0;i<3;i++){
            var id=Identifier.of("world",names[i]);
            Registry.register(Registries.BLOCK,id,blocks[i]);
            products[i]=Registry.register(Registries.ITEM,id,new BlockItem(blocks[i],new Item.Settings()));
        }
        ServerPlayConnectionEvents.DISCONNECT.register((h,server)->rest.remove(h.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server->rest.clear());
        UseBlockCallback.EVENT.register((user,w,hand,hit)->{
            BlockState b=w.getBlockState(hit.getBlockPos());
            if(hand!=Hand.MAIN_HAND||user.isSpectator()||w.getRegistryKey()!=World.OVERWORLD)return ActionResult.PASS;
            if(!b.isOf(CHAIR)&&!(b.getBlock() instanceof BedBlock&&user.isSneaking()))return ActionResult.PASS;
            if(user instanceof ServerPlayerEntity p){
                if(rest.remove(p.getUuid())==null){
                    rest.put(p.getUuid(),hit.getBlockPos().toImmutable());
                    p.sendMessage(Text.literal("Отдых начат. Оставайся рядом."),true);
                }else p.sendMessage(Text.literal("Отдых завершён"),true);
            }
            return ActionResult.SUCCESS;
        });
        CommandRegistrationCallback.EVENT.register((d,r,e)->d.register(literal("homecare")
            .then(argument("option",IntegerArgumentType.integer(0,6)).executes(ctx->buy(ctx.getSource().getPlayerOrThrow(),IntegerArgumentType.getInteger(ctx,"option"))))));
    }
    boolean resting(ServerPlayerEntity p,boolean moving){
        BlockPos pos=rest.get(p.getUuid());
        if(pos==null)return false;
        if(!moving&&p.isAlive()&&p.getWorld().getRegistryKey()==World.OVERWORLD&&p.squaredDistanceTo(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)<9){
            Block b=p.getWorld().getBlockState(pos).getBlock();
            if(b==CHAIR||b instanceof BedBlock)return true;
        }
        rest.remove(p.getUuid());return false;
    }
    private int buy(ServerPlayerEntity p,int option){
        LifeState s=store.get().get(p.getUuid());
        if(!s.configured||s.phoneChargeSeconds<1||p.isSpectator()||
            (!p.getMainHandStack().isOf(WorldMod.PHONE)&&!p.getOffHandStack().isOf(WorldMod.PHONE)))return 0;
        if(option>=4){
            int price=new int[]{650,900,450}[option-4];
            if(!s.debit(price)){say(p,"Недостаточно средств");return 0;}
            p.giveItemStack(new ItemStack(products[option-4]));
            store.get().save(p.getUuid());say(p,"Мебель доставлена. −"+price+" ₴");return 1;
        }
        if(p.getWorld().getRegistryKey()!=World.OVERWORLD||!s.inside(p.getBlockX(),p.getBlockY(),p.getBlockZ())){
            say(p,"Для ремонта зайди в свой дом.");return 0;
        }
        World w=p.getWorld();
        Map<BlockPos,Block> changes=new LinkedHashMap<>();
        for(int x=0;x<8;x++)for(int z=0;z<8;z++)for(int y=0;y<=4;y++){
            BlockPos pos=new BlockPos(s.homeX+x,s.homeY+y,s.homeZ+z);
            BlockState state=w.getBlockState(pos);
            boolean wall=x==0||x==7||z==0||z==7;
            boolean window=y==2&&((x==0||x==7)&&(z==2||z==5)||(z==0||z==7)&&(x==2||x==5));
            if(w.getBlockEntity(pos)!=null)continue;
            if(option==0&&window&&state.isAir()&&w.getOtherEntities(null,new net.minecraft.util.math.Box(pos)).isEmpty())changes.put(pos,Blocks.GLASS);
            if(!state.isOf(Blocks.COBBLESTONE))continue;
            if(option==1&&y==0)changes.put(pos,Blocks.OAK_PLANKS);
            if(option==2&&wall&&y>0&&y<4&&!window)changes.put(pos,Blocks.WHITE_TERRACOTTA);
            if(option==3&&y==4)changes.put(pos,Blocks.SPRUCE_PLANKS);
        }
        if(changes.isEmpty()){say(p,"На этом участке ремонт не требуется.");return 0;}
        int price=new int[]{160,380,520,420}[option];
        if(!s.debit(price)){say(p,"Недостаточно средств");return 0;}
        int count=0;
        for(var entry:changes.entrySet())if(w.setBlockState(entry.getKey(),entry.getValue().getDefaultState(),Block.NOTIFY_ALL))count++;
        if(count==0){s.cash+=price;say(p,"Ремонт отменён. Средства возвращены наличными.");}
        else say(p,"Обновлено блоков: "+count+" • −"+price+" ₴");
        store.get().save(p.getUuid());return count;
    }
    private void say(ServerPlayerEntity p,String line){p.sendMessage(Text.literal(line),false);}
}

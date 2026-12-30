package world;

import java.util.*;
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

public final class Fitness {
    public static final Block BENCH=new Block(AbstractBlock.Settings.create().strength(2).nonOpaque());
    static final Item ITEM=new BlockItem(BENCH,new Item.Settings());
    private static final class SetState {
        final BlockPos pos;
        boolean down;
        int reps,ticks;
        SetState(BlockPos pos){this.pos=pos;}
    }
    private final Map<UUID,SetState> sessions=new HashMap<>();
    void register(){
        var id=Identifier.of("world","bench");
        Registry.register(Registries.BLOCK,id,BENCH);
        Registry.register(Registries.ITEM,id,ITEM);
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->sessions.remove(handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server->sessions.clear());
        UseBlockCallback.EVENT.register((user,w,hand,hit)->{
            if(!w.getBlockState(hit.getBlockPos()).isOf(BENCH)||hand!=Hand.MAIN_HAND||user.isSpectator()||w.getRegistryKey()!=World.OVERWORLD)return ActionResult.PASS;
            if(user instanceof ServerPlayerEntity p){
                if(sessions.remove(p.getUuid())==null){
                    sessions.put(p.getUuid(),new SetState(hit.getBlockPos().toImmutable()));
                    p.sendMessage(Text.literal("Сделай 6 приседаний за 30 секунд. Нажимай и отпускай Shift."),false);
                }else p.sendMessage(Text.literal("Тренировка остановлена"),true);
            }
            return ActionResult.SUCCESS;
        });
    }
    void tick(ServerPlayerEntity p,LifeStore store){
        UUID id=p.getUuid();
        SetState set=sessions.get(id);
        if(set==null)return;
        BlockPos b=set.pos;
        if(++set.ticks>600||p.isSpectator()||!p.isAlive()||p.getWorld().getRegistryKey()!=World.OVERWORLD||
            p.squaredDistanceTo(b.getX()+.5,b.getY()+.5,b.getZ()+.5)>16||!p.getWorld().getBlockState(b).isOf(BENCH)){
            sessions.remove(id);p.sendMessage(Text.literal("Подход прерван"),true);return;
        }
        if(set.ticks%4!=0)return;
        LifeState s=store.get(id);
        if(!s.configured||s.energy<8){sessions.remove(id);p.sendMessage(Text.literal("Нужно 8 энергии"),true);return;}
        if(set.down&&!p.isSneaking())set.reps++;
        set.down=p.isSneaking();
        if(set.reps==6){
            sessions.remove(id);s.exercise();store.save(id);
            p.sendMessage(Text.literal("Подход завершён! Максимум энергии "+s.maxEnergy),true);
        }else p.sendMessage(Text.literal("Приседания "+set.reps+"/6  •  "+(set.down?"Встань":"Присядь")+"  •  "+((619-set.ticks)/20)+" с"),true);
    }
}

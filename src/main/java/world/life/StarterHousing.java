package world.life;

import net.minecraft.block.*;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;

import java.util.Random;

/** Small, worn starter home built only on an unoccupied natural plot near world spawn. */
public final class StarterHousing {
    private StarterHousing(){}
    public static boolean create(ServerPlayerEntity p, LifeState data, LifeStore store, ServerWorld world){
        if(data.housingAttempted) return data.homeOwned;
        data.housingAttempted=true;
        Random random=new Random(world.getSeed()^p.getUuid().getMostSignificantBits());
        BlockPos village=world.locateStructure(net.minecraft.registry.tag.StructureTags.VILLAGE,world.getSpawnPos(),64,false);
        BlockPos spawn=village==null?world.getSpawnPos():village;
        // Bounded search, a few loaded chunks near spawn. Do not bulldoze structures.
        for(int attempt=0;attempt<100;attempt++){
            int dx=(attempt==0?16:random.nextInt(97)-48), dz=(attempt==0?16:random.nextInt(97)-48);
            int x=spawn.getX()+dx,z=spawn.getZ()+dz;
            if(store.hasHouseNear(x,z))continue;
            int y=world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z);
            for(int a=-1;a<=8;a++)for(int b=-1;b<=8;b++)
                y=Math.max(y,world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x+a,z+b));
            if(!safe(world,x,y,z))continue;
            build(world,x,y,z,random);
            data.homeOwned=true;data.homeX=x;data.homeY=y;data.homeZ=z;data.homeDimension="minecraft:overworld";
            BlockPos interior=new BlockPos(x+3,y+1,z+4);
            p.teleport(world,interior.getX()+0.5,interior.getY(),interior.getZ()+0.5,0,0);
            p.setSpawnPoint(world.getRegistryKey(), interior,0,true,false);
            p.sendMessage(Text.literal("Твой стартовый дом готов. Налоги начисляются раз в неделю."),false);
            return true;
        }
        // Fallback: prepare a raised plot rather than require naturally flat terrain.
        for(int radius=48;radius<=256;radius+=16){
            for(int side=0;side<4;side++){
                int x=spawn.getX()+(side==0?radius:side==1?-radius:0);
                int z=spawn.getZ()+(side==2?radius:side==3?-radius:0);
                if(store.hasHouseNear(x,z))continue;
                int y=world.getBottomY()+5;
                for(int a=-1;a<=8;a++)for(int b=-1;b<=8;b++)
                    y=Math.max(y,world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x+a,z+b));
                if(y+7>=world.getTopY())continue;
                for(int a=0;a<=7;a++)for(int b=0;b<=7;b++){
                    int ground=world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x+a,z+b);
                    for(int h=ground;h<y;h++)set(world,x+a,h,z+b,Blocks.COBBLESTONE.getDefaultState());
                }
                build(world,x,y,z,random);
                data.homeOwned=true;data.homeX=x;data.homeY=y;data.homeZ=z;data.homeDimension="minecraft:overworld";
                BlockPos interior=new BlockPos(x+3,y+1,z+4);
                p.teleport(world,interior.getX()+0.5,interior.getY(),interior.getZ()+0.5,0,0);
                p.setSpawnPoint(world.getRegistryKey(),interior,0,true,false);
                store.save(p.getUuid());
                return true;
            }
        }
        data.housingAttempted=false;
        p.sendMessage(Text.literal("Не найдена свободная ровная площадка для дома. Можно продолжать ванильную игру и повторить /world home позже."),false);
        return false;
    }
    private static boolean safe(ServerWorld w,int x,int y,int z){
        if(y <= w.getBottomY()+4 || y+7>=w.getTopY())return false;
        for(int a=-1;a<=8;a++)for(int b=-1;b<=8;b++){
            int ground=w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x+a,z+b);
            if(Math.abs(ground-y)>3)return false;
            BlockState soil=w.getBlockState(new BlockPos(x+a,ground-1,z+b));
            if(!soil.isOf(Blocks.GRASS_BLOCK)&&!soil.isOf(Blocks.DIRT)&&!soil.isOf(Blocks.COARSE_DIRT)&&!soil.isOf(Blocks.SAND)&&!soil.isOf(Blocks.PODZOL))return false;
            for(int h=ground;h<=y+5;h++){
                BlockState s=w.getBlockState(new BlockPos(x+a,h,z+b));
                if(!s.isAir()&&!s.isReplaceable())return false;
                if(!s.getFluidState().isEmpty())return false;
            }
        }
        return true;
    }
    private static void set(ServerWorld w,int x,int y,int z,BlockState s){w.setBlockState(new BlockPos(x,y,z),s,Block.NOTIFY_LISTENERS);}
    private static void build(ServerWorld w,int x,int y,int z,Random r){
        Block[] walls={Blocks.BRICKS,Blocks.WHITE_TERRACOTTA,Blocks.LIGHT_GRAY_TERRACOTTA,Blocks.SANDSTONE};
        Block wall=walls[r.nextInt(walls.length)];
        Block floor=r.nextBoolean()?Blocks.SPRUCE_PLANKS:Blocks.OAK_PLANKS;
        Block roof=r.nextBoolean()?Blocks.DARK_OAK_PLANKS:Blocks.SPRUCE_PLANKS;
        for(int a=0;a<=7;a++)for(int b=0;b<=7;b++){
            for(int h=-3;h<0;h++){
                BlockPos pos=new BlockPos(x+a,y+h,z+b);
                if(w.getBlockState(pos).isAir()||w.getBlockState(pos).isReplaceable())set(w,x+a,y+h,z+b,Blocks.COBBLESTONE.getDefaultState());
            }
            set(w,x+a,y,z+b,(r.nextInt(12)==0?Blocks.COBBLESTONE:floor).getDefaultState());
            for(int h=1;h<=3;h++){
                if(a==0||a==7||b==0||b==7){
                    boolean window=h==2&&((a==0||a==7)&&(b==2||b==5)||(b==0||b==7)&&(a==2||a==5));
                    boolean door=b==0&&(a==3)&&h<=2;
                    Block material=door?Blocks.AIR:window?(r.nextInt(5)==0?Blocks.AIR:Blocks.GLASS_PANE):(r.nextInt(10)==0?Blocks.COBBLESTONE:wall);
                    set(w,x+a,y+h,z+b,material.getDefaultState());
                } else set(w,x+a,y+h,z+b,Blocks.AIR.getDefaultState());
            }
            set(w,x+a,y+4,z+b,(r.nextInt(15)==0?Blocks.COBBLESTONE:roof).getDefaultState());
        }
        for(int a=-1;a<=8;a++)for(int b=-1;b<=8;b++)
            if(a==-1||a==8||b==-1||b==8)set(w,x+a,y+4,z+b,roof.getDefaultState());
        set(w,x+3,y,z-1,Blocks.COBBLESTONE.getDefaultState());
        var door=Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING,Direction.NORTH);
        set(w,x+3,y+1,z,door.with(DoorBlock.HALF,DoubleBlockHalf.LOWER));
        set(w,x+3,y+2,z,door.with(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        var bed=Blocks.GRAY_BED.getDefaultState().with(BedBlock.FACING,Direction.EAST);
        set(w,x+1,y+1,z+6,bed.with(BedBlock.PART,BedPart.FOOT));
        set(w,x+2,y+1,z+6,bed.with(BedBlock.PART,BedPart.HEAD));
        // Vanilla items and shelter remain usable without any custom dependency.
        set(w,x+6,y+1,z+6,Blocks.CRAFTING_TABLE.getDefaultState());
        set(w,x+6,y+1,z+5,Blocks.CHEST.getDefaultState());
        set(w,x+1,y+1,z+1,Blocks.TORCH.getDefaultState());
        set(w,x+6,y+1,z+1,Blocks.TORCH.getDefaultState());
    }
}

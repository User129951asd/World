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

import net.minecraft.entity.EntityType;
import net.minecraft.entity.passive.VillagerEntity;
import java.util.*;

public final class StarterHousing {
    private StarterHousing(){}
    static final class District {
        int x,y,z;
        Map<UUID,Integer> plots=new LinkedHashMap<>();
        District(int x,int y,int z){this.x=x;this.y=y;this.z=z;}
        BlockPos home(int slot){return new BlockPos(x+3+slot*12,y,z+18);}
    }
    public static boolean create(ServerPlayerEntity p,LifeState s,LifeStore store,ServerWorld w){
        if(s.homeOwned||s.housingAttempted)return s.homeOwned;
        UUID id=p.getUuid();
        District d=store.districts.stream().filter(t->t.plots.containsKey(id)).findFirst().orElse(null);
        if(d==null){
            for(District town:store.districts){
                if(town.plots.size()<4&&clear(w,town.home(town.plots.size()))){d=town;break;}
            }
        }
        if(d==null){
            d=generate(w,store.districts.size());
            store.districts.add(d);
        }
        int slot=d.plots.size();
        d.plots.putIfAbsent(id,slot);
        store.saveDistricts();
        BlockPos base=d.home(d.plots.get(id)), inside=base.add(3,1,4);
        if(!clear(w,base))throw new IllegalStateException("Blocked home "+inside);
        s.homeX=base.getX();s.homeY=base.getY();s.homeZ=base.getZ();
        s.homeDimension="minecraft:overworld";
        s.homeOwned=true;s.housingAttempted=true;
        s.lastTaxWeek=Math.max(0,w.getTimeOfDay()/24000L)/7;
        p.teleport(w,inside.getX()+.5,inside.getY(),inside.getZ()+.5,180,0);
        p.setSpawnPoint(w.getRegistryKey(),inside,180,true,false);
        store.save(id);
        p.sendMessage(Text.literal("Добро пожаловать! Твой дом №"+(d.plots.get(id)+1)+" на Садовой улице."),false);
        return true;
    }
    private static boolean clear(ServerWorld w,BlockPos b){
        BlockPos floor=b.add(3,0,4);
        return w.getBlockState(floor).isSolidBlock(w,floor)&&w.getBlockState(floor.up()).isAir()&&w.getBlockState(floor.up(2)).isAir();
    }
    private static District generate(ServerWorld w,int index){
        BlockPos spawn=w.getSpawnPos();
        int bx=(spawn.getX()>>4)*16+index*160,bz=(spawn.getZ()>>4)*16+32;
        District best=null;
        int bestScore=Integer.MAX_VALUE;
        for(int k=0;k<12;k++){
            int x=bx+(k%2)*80,z=bz+(k/2)*48;
            if(!w.getWorldBorder().contains(new BlockPos(x,64,z))||!w.getWorldBorder().contains(new BlockPos(x+63,64,z+29)))continue;
            for(int a=0;a<4;a++)for(int b=0;b<2;b++)w.getChunk((x>>4)+a,(z>>4)+b);
            int min=Integer.MAX_VALUE,max=w.getBottomY()+4;
            for(int a=0;a<64;a++)for(int b=0;b<30;b++){
                int surface=w.getTopY(Heightmap.Type.WORLD_SURFACE,x+a,z+b);
                max=Math.max(surface,max);min=Math.min(surface,min);
            }
            if(max+7>=w.getTopY())continue;
            if(max-min<bestScore){best=new District(x,max,z);bestScore=max-min;}
            if(bestScore<=6||k>=2&&best!=null)break;
        }
        if(best==null)throw new IllegalStateException("No room under build ceiling or inside world border");
        int x=best.x,y=best.y,z=best.z;
        Random r=new Random(w.getSeed()^((long)x<<32)^z);
        for(int a=0;a<64;a++)for(int b=0;b<30;b++){
            int ground=w.getTopY(Heightmap.Type.WORLD_SURFACE,x+a,z+b);
            boolean pillar=a%5==0&&b%5==0;
            for(int h=Math.max(ground,y-(pillar?64:3));h<y;h++)set(w,x+a,h,z+b,Blocks.STONE_BRICKS.getDefaultState());
            Block tile=b>=12&&b<=15?((b==13&&a%6<3)?Blocks.WHITE_CONCRETE:Blocks.GRAY_CONCRETE):
                b>=10&&b<=17||a%12==6?Blocks.SMOOTH_STONE:Blocks.GRASS_BLOCK;
            set(w,x+a,y,z+b,tile.getDefaultState());
            if(a==0||a==63||b==0||b==29){
                if(b!=0||a!=1&&a!=62)set(w,x+a,y+1,z+b,Blocks.IRON_BARS.getDefaultState());
            }
        }
        for(int a:new int[]{1,62}){
            int bottom=Math.max(y-64,w.getTopY(Heightmap.Type.WORLD_SURFACE,x+a,z-1));
            for(int h=y;h>=bottom;h--){
                if(w.getBlockState(new BlockPos(x+a,h,z)).isAir())set(w,x+a,h,z,Blocks.STONE_BRICKS.getDefaultState());
                set(w,x+a,h,z-1,Blocks.LADDER.getDefaultState().with(LadderBlock.FACING,Direction.NORTH));
            }
        }
        for(int i=0;i<4;i++)build(w,x+3+i*12,y,z+18,r);
        for(int i=0;i<5;i++){
            int xx=x+3+i*12;
            build(w,xx,y,z+2,r);
            set(w,xx+2,y+1,z+8,Blocks.AIR.getDefaultState());
            set(w,xx+3,y+1,z+2,Blocks.BRICKS.getDefaultState());
            set(w,xx+3,y+2,z+2,Blocks.BRICKS.getDefaultState());
            door(w,xx+3,y+1,z+9,Direction.SOUTH);
            for(int j=0;j<4;j++){
                int xp=xx+(j<2?1:5),zp=z+3+(j%2)*3;
                bed(w,xp,y+1,zp);
                resident(w,xx+2+j,y+1,z+5,i*4+j);
            }
            for(int j=1;j<=3;j++)set(w,xx-2,y+j,z+10,Blocks.ANDESITE_WALL.getDefaultState());
            set(w,xx-2,y+4,z+10,Blocks.SEA_LANTERN.getDefaultState());
        }
        build(w,x+51,y,z+18,r);
        for(int i=0;i<8;i++)set(w,x+51+i,y+3,z+18,Blocks.GREEN_CONCRETE.getDefaultState());
        for(int i=1;i<=6;i++)set(w,x+57,y+1,z+18+i,Blocks.BARREL.getDefaultState());
        resident(w,x+55,y+1,z+22,20);
        for(int a=59;a<=62;a++)for(int b=18;b<=26;b++)
            set(w,x+a,y,z+b,Blocks.RED_TERRACOTTA.getDefaultState());
        for(int b:new int[]{19,22,25})set(w,x+61,y+1,z+b,world.Fitness.BENCH.getDefaultState());
        var guard=EntityType.IRON_GOLEM.create(w);
        if(guard!=null){guard.refreshPositionAndAngles(x+31.5,y+1,z+14.5,0,0);w.spawnEntity(guard);}
        return best;
    }
    private static void resident(ServerWorld w,int x,int y,int z,int i){
        VillagerEntity v=EntityType.VILLAGER.create(w);
        if(v==null)return;
        v.refreshPositionAndAngles(x+.5,y,z+.5,180,0);
        v.setPersistent();
        v.setCustomName(Text.literal("Тарас Оля Лев Мира Лиза Олег Антон Катя Яна Павел Саша София Анна Лилия Марк Иван Дарья Артём Ирина Денис Надежда".split(" ")[i]));
        v.addCommandTag(i==20?"world_grocer":"world_resident");
        if(i==20)v.setAiDisabled(true);
        w.spawnEntity(v);
    }
    private static void door(ServerWorld w,int x,int y,int z,Direction face){
        var state=Blocks.OAK_DOOR.getDefaultState().with(DoorBlock.FACING,face);
        set(w,x,y,z,state.with(DoorBlock.HALF,DoubleBlockHalf.LOWER));
        set(w,x,y+1,z,state.with(DoorBlock.HALF,DoubleBlockHalf.UPPER));
    }
    private static void bed(ServerWorld w,int x,int y,int z){
        var state=Blocks.GRAY_BED.getDefaultState().with(BedBlock.FACING,Direction.EAST);
        set(w,x,y,z,state.with(BedBlock.PART,BedPart.FOOT));
        set(w,x+1,y,z,state.with(BedBlock.PART,BedPart.HEAD));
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

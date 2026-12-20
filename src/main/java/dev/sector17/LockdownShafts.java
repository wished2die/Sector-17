package dev.sector17;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.phys.AABB;
import static dev.sector17.Lockdown.tile;

/** The two procedural generators in Lockdown use absolute 1.12 Y coordinates. */
final class LockdownShafts {
    final Map<BlockPos,BlockState> plan=new LinkedHashMap<>();
    private BlockPos loot;
    private void put(BlockPos pos,String id){plan.put(pos,tile(id).defaultBlockState());}
    private void wall(BlockPos bottom,int height){
        for(int i=0;i<height;i++)put(bottom.above(i),"wall087");
    }
    private void clear(BlockPos floor){
        for(int y=1;y<=4;y++)plan.put(floor.above(y),Blocks.AIR.defaultBlockState());
        put(floor.above(5),"wall087");
    }
    void hole(BlockPos top){
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
            var base=top.offset(x,6-top.getY(),z);
            for(int y=1;y<=top.getY()-6;y++)plan.put(base.above(y),Blocks.AIR.defaultBlockState());
            put(base,"item_generator");
        }
    }
    void stairs(BlockPos start,Direction forward){
        var side=forward.getClockWise();
        var back=start.relative(side,-2).below(7).relative(forward,6);
        while(back.getY()>10){
            flight(start,side,forward);
            flight(back,side.getOpposite(),forward.getOpposite());
            start=start.below(15);back=back.below(15);
        }
        var trigger=back.relative(forward,-9).relative(side,3).above(8);
        put(trigger,"scp087_spawner");
        loot=trigger.relative(side,3);
        plan.put(loot,Blocks.CHEST.defaultBlockState());
    }
    private void flight(BlockPos start,Direction side,Direction forward){
        BlockPos last=start;
        for(int step=0;step<8;step++)for(int row=0;row<5;row++){
            last=start.relative(side,row).below(step).relative(forward,step);
            plan.put(last,tile("stairs087").defaultBlockState().setValue(LockdownBlock.FACING,forward));
            clear(last);
            if(row==0){
                for(int y=1;y<=4;y++)put(last.above(y),"fence087");
                put(last.above().relative(forward),"fence087");
            }
            if(row==4)wall(last.relative(side),5);
        }
        for(int row=0;row<5;row++)for(int j=0;j<11;j++){
            var floor=last.relative(forward,row).relative(side,-j);
            put(floor,"platform087");clear(floor);
            if(row==0&&j>=4&&j<=6){
                for(int y=1;y<=4;y++)put(floor.above(y),"fence087");
                if(j==6)put(floor.relative(forward,-1).above(),"fence087");
            }
            var edge=floor.relative(forward).above();
            wall(row==4?edge:edge.relative(side),4);
            if(j==10)wall(floor.relative(side,-1).above(),4);
        }
    }
    static boolean build(ServerPlayer player,BlockPos anchor,String number,boolean preview){
        var level=player.level();var forward=player.getDirection();
        var shaft=new LockdownShafts();
        boolean hole=number.equals("1437");
        if(anchor.getY()<(hole?8:18)){
            Profile.tip(player,"Недостаточная глубина для SCP-"+number);return false;
        }
        if(hole)shaft.hole(anchor.relative(forward,2));
        else shaft.stairs(anchor.relative(forward).relative(forward.getClockWise(),-2),forward);
        // Preflight the entire excavation before writing even one block.
        for(var entry:shaft.plan.entrySet()){
            var pos=entry.getKey();
            if(!level.isInWorldBounds(pos)||!level.getWorldBorder().isWithinBounds(pos)
                ||!level.mayInteract(player,pos)||level.getBlockEntity(pos)!=null
                ||level.getBlockState(pos).getDestroySpeed(level,pos)<0
                ||(!entry.getValue().isAir()&&level.players().stream().anyMatch(p->p.getBoundingBox().intersects(new AABB(pos))))){
                Profile.tip(player,"Шахта пересекает защищённый блок, контейнер или игрока");return false;
            }
        }
        if(preview){
            for(var pos:shaft.plan.keySet())if(pos.getY()==anchor.getY())LockdownRooms.marker(level,pos,"preview_block");
            LockdownRooms.marker(level,anchor,"green_preview");
            Profile.tip(player,"SCP-"+number+" · раскопки до Y="+shaft.plan.keySet().stream().mapToInt(BlockPos::getY).min().orElseThrow());
            return true;
        }
        shaft.plan.forEach((pos,state)->level.setBlock(pos,state,2));
        if(shaft.loot!=null&&level.getBlockEntity(shaft.loot) instanceof ChestBlockEntity chest)
            chest.setLootTable(BuiltInLootTables.STRONGHOLD_CORRIDOR,level.random.nextLong());
        if(hole){
            var center=anchor.relative(forward,2).atY(6);
            if(level.getBlockEntity(center) instanceof LDStation station){
                station.holeDepth=anchor.getY()-6;station.setChanged();
            }
            level.scheduleTick(center,tile("item_generator"),600+level.random.nextInt(10)*20);
        }
        Profile.learn(player,"ld_"+number,20);
        return true;
    }
}

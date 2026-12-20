package dev.sector17;

import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorSettings;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import static dev.sector17.Sector.*;

// Local coordinates are confined to one chunk. No neighbor loads in worldgen.
final class Store extends FlatLevelSource {
    static final MapCodec<Store> STORE_CODEC=FlatLevelGeneratorSettings.CODEC.fieldOf("settings").xmap(Store::new,Store::settings);
    static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS=DeferredRegister.create(Registries.CHUNK_GENERATOR,ID);
    static final Map<String,DeferredBlock<? extends Block>> decor=new LinkedHashMap<>();
    static final List<String> sounds=List.of("patient_breath","patient_hurt","patient_end","patient_strike","patient_step","patient_rise","store_open","store_close","staff_call","store_hum");
    Store(FlatLevelGeneratorSettings settings){super(settings);}
    @Override protected MapCodec<? extends ChunkGenerator> codec(){return STORE_CODEC;}
    static void register(IEventBus bus){
        GENERATORS.register("store",()->STORE_CODEC);GENERATORS.register(bus);
        for(String key:"tile arrow stripe blue column beam ceiling light exit rack boxes counter oak glass price cafe beds chairs stock checkout sofa cushion mattress".split(" ")){
            String name="store_"+key;
            var block=BLOCKS.registerBlock(name,p->{
                if(key.equals("arrow"))return new Approach(p);
                if(key.equals("light"))return new Strip(p);
                if(key.equals("glass"))return new TransparentBlock(p.strength(.4f).noOcclusion().sound(SoundType.GLASS));
                return new Block(p.strength(key.equals("ceiling")?-1:2.5f,9)
                    .sound(key.equals("boxes")||key.equals("oak")?SoundType.WOOD:SoundType.METAL)
                    .lightLevel(s->key.equals("exit")?13:key.equals("price")?4:0));
            });
            decor.put(key,block);items.put(name,ITEMS.registerSimpleBlockItem(block));
        }
        for(var name:sounds)Facility.FX.put("ld_"+name,Facility.SOUNDS.register("ld_"+name,()->SoundEvent.createVariableRangeEvent(id("ld_"+name))));
    }
    static boolean open(Level l){long t=l.getDayTime()%24000;return t<13000||t>=23000;}
    static final class Approach extends Block{
        Approach(Properties p){super(p.strength(3));}
        @Override public void stepOn(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.Entity entity){
            if(entity instanceof ServerPlayer player)approach(player,pos);
            super.stepOn(level,pos,state,entity);
        }
    }
    static final class Strip extends Block{
        Strip(Properties p){
            super(p.strength(1).sound(SoundType.GLASS).lightLevel(s->s.getValue(BlockStateProperties.LIT)?15:0));
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT,true));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(BlockStateProperties.LIT);}
        @Override protected void onPlace(BlockState s,Level level,BlockPos pos,BlockState old,boolean moving){
            if(level instanceof ServerLevel l&&l.dimension()==Expeditions.SHOP)l.scheduleTick(pos,this,20);
        }
        @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random){
            if(l.dimension()!=Expeditions.SHOP)return;
            if(state.getValue(BlockStateProperties.LIT)!=open(l))l.setBlock(pos,state.cycle(BlockStateProperties.LIT),2);
            l.scheduleTick(pos,this,40+random.nextInt(20));
        }
    }
    static BlockState state(String name){return decor.get(name).get().defaultBlockState();}
    record Cell(int x,int y,int z,String block){}
    static final Cell[] AISLE=Lockdown.read("aisle",Cell[].class);
    static BlockPos threshold(Direction dir){
        return switch(dir){
            case NORTH -> new BlockPos(8,0,-2);
            case SOUTH -> new BlockPos(7,0,17);
            case EAST -> new BlockPos(17,0,8);
            case WEST -> new BlockPos(-2,0,7);
            default -> throw new IllegalArgumentException();
        };
    }
    static void aisle(WorldGenLevel l,BlockPos origin,Direction dir){
        var side=dir.getClockWise();
        for(int z=-1;z<=12;z++)for(int x=-5;x<=5;x++)for(int y=0;y<=7;y++)
            l.setBlock(origin.relative(dir,z).relative(side,x).above(y),Blocks.AIR.defaultBlockState(),2);
        for(var cell:AISLE){
            var s=state(cell.block());
            if(s.getBlock() instanceof Strip)s=s.setValue(BlockStateProperties.LIT,open(l.getLevel()));
            l.setBlock(origin.relative(dir,cell.z()).relative(side,cell.x()).above(cell.y()),s,2);
        }
    }
    static Direction entrance(ServerLevel l,BlockPos feet){
        for(var dir:Direction.Plane.HORIZONTAL){
            if(l.getBlockState(feet.relative(dir)).is(block("scp_3008")))continue;
            var center=doorwayCenter(l,feet,dir);
            var threshold=center.relative(dir.getOpposite(),4).below();
            if(l.getBlockState(threshold).is(decor.get("arrow").get())
                &&l.getBlockState(threshold.relative(dir.getClockWise())).is(decor.get("arrow").get()))return dir;
        }
        return null;
    }
    static BlockPos doorwayCenter(ServerLevel l,BlockPos feet,Direction dir){
        var side=dir.getClockWise();
        int left=0,right=0;
        while(left<6&&l.getBlockState(feet.relative(side,-left-1)).is(block("scp_3008")))left++;
        while(right<6&&l.getBlockState(feet.relative(side,right+1)).is(block("scp_3008")))right++;
        return feet.relative(side,(right-left)/2);
    }
    static int section(long seed,int x,int z){
        if(x==0&&z==0)return 0;
        return RandomSource.create(seed^net.minecraft.util.Mth.getSeed(x,3008,z)).nextInt(8);
    }
    static boolean exit(int x,int z){return Math.floorMod(x,7)==0&&Math.floorMod(z,7)==0;}
    @Override public void buildSurface(WorldGenRegion region,StructureManager structures,RandomState random,ChunkAccess chunk){
        var c=chunk.getPos();
        room(region,new BlockPos(c.getMinBlockX(),-1,c.getMinBlockZ()),section(region.getSeed(),c.x,c.z),exit(c.x,c.z));
        for(var dir:Direction.Plane.HORIZONTAL)if(c.x==dir.getStepX()&&c.z==dir.getStepZ())aisle(region,threshold(dir),dir);
    }
    static void room(WorldGenLevel level,BlockPos at,int variant,boolean gate){
        new Layout(level,at).build(variant,gate);
    }
    // Older saves can keep their flat generator. Fit out only untouched chunks.
    static boolean furnishFlatChunk(ServerLevel level,int x,int z){
        if(!(level.getChunkSource().getGenerator() instanceof FlatLevelSource))return false;
        var origin=new BlockPos(x*16,-1,z*16);
        if(!level.getBlockState(origin).is(Blocks.SMOOTH_STONE))return false;
        for(var pos:BlockPos.betweenClosed(origin,origin.offset(15,9,15))){
            var state=level.getBlockState(pos);
            if(pos.getY()==-1?!state.is(Blocks.SMOOTH_STONE):!state.isAir())return false;
        }
        room(level,origin,section(level.getSeed(),x,z),exit(x,z));
        for(var dir:Direction.Plane.HORIZONTAL){
            if(x==dir.getStepX()&&z==dir.getStepZ())aisle(level,threshold(dir),dir);
        }
        return true;
    }
    private record Layout(WorldGenLevel l,BlockPos a){
        void set(int x,int y,int z,BlockState s){l.setBlock(a.offset(x,y,z),s,2);}
        void put(int x,int y,int z,String k){set(x,y,z,state(k));}
        void box(int x,int y,int z,int endX,int endY,int endZ,String k){
            var s=state(k);
            for(int i=x;i<=endX;i++)for(int j=y;j<=endY;j++)for(int t=z;t<=endZ;t++)set(i,j,t,s);
        }
        void snacks(int x,int z){
            set(x,1,z,Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.UP));
            if(l.getBlockEntity(a.offset(x,1,z)) instanceof RandomizableContainerBlockEntity bin)
                bin.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,id("chests/snacks")),a.asLong()^l.getSeed());
        }
        void build(int v,boolean gate){
            box(0,0,0,15,0,15,"tile");box(0,9,0,15,9,15,"ceiling");
            for(int k:new int[]{0,8}){
                box(k,8,0,k,8,15,"beam");box(0,8,k,15,8,k,"beam");
            }
            for(int x:new int[]{3,12})for(int z:new int[]{3,12}){
                box(x,1,z,x,7,z,"column");put(x,3,z,"blue");put(x,4,z,"price");
            }
            for(int x:new int[]{5,10})for(int z:new int[]{1,6,11})
                for(int i=0;i<3;i++)set(x,8,z+i,state("light").setValue(BlockStateProperties.LIT,open(l.getLevel())));
            for(int i=0;i<16;i++){
                put(6,0,i,"stripe");put(9,0,i,"stripe");put(i,0,6,"stripe");put(i,0,9,"stripe");
            }
            put(7,0,4,"arrow");put(7,0,12,"arrow");
            // Four display bays surround two continuous three-block-wide aisles.
            for(int x:new int[]{1,10})for(int z:new int[]{1,10}){
                int bay=(x==1?0:1)+(z==1?0:2);
                switch(v){
                    case 0 -> {
                        box(x,1,z,x+3,1,z,"sofa");box(x,2,z,x+3,2,z,"cushion");
                        box(x,1,z+1,x+3,1,z+1,"sofa");put(x+1,1,z+3,"oak");put(x+2,1,z+3,"oak");
                        if(bay==1)snacks(x+3,z+4);
                    }
                    case 1 -> {
                        box(x,1,z,x+3,4,z,"oak");
                        box(x,1,z+1,x+1,2,z+1,"glass");
                        box(x+2,1,z+1,x+3,2,z+1,"counter");
                        put(x+1,1,z+3,"sofa");put(x+3,1,z+3,"sofa");
                        put(x+2,1,z+4,"oak");put(x+1,4,z+1,"price");
                    }
                    case 2 -> {
                        box(x,1,z,x+3,2,z,"oak");box(x,1,z+1,x+1,1,z+3,"mattress");
                        put(x+3,1,z+1,"counter");put(x+3,2,z+1,"price");
                    }
                    case 3 -> {
                        for(int j:new int[]{0,3}){
                            box(x,1,z+j,x+4,5,z+j,"rack");
                            for(int y:new int[]{2,4})box(x+1,y,z+j,x+3,y,z+j,"boxes");
                        }
                    }
                    case 4 -> {
                        for(int j:new int[]{0,3}){
                            box(x+j,1,z,x+j,6,z+4,"rack");
                            for(int y:new int[]{2,4,5})box(x+j,y,z+1,x+j,y,z+3,"boxes");
                        }
                        put(x+1,1,z+1,"boxes");put(x+2,1,z+1,"boxes");
                    }
                    case 5 -> {
                        if(bay<2){box(x,1,z,x+4,3,z,"blue");box(x,1,z+3,x+4,1,z+3,"counter");snacks(x+2,z+3);}
                        else {box(x,1,z,x+3,1,z,"sofa");box(x,1,z+2,x+3,1,z+2,"oak");box(x,1,z+4,x+3,1,z+4,"sofa");}
                    }
                    case 6 -> {
                        box(x,1,z,x+1,1,z+4,"counter");put(x+1,2,z+1,"checkout");
                        box(x+3,1,z,x+3,3,z,"rack");put(x+3,4,z,"price");
                    }
                    default -> {
                        box(x,1,z,x+4,4,z,"oak");box(x,1,z+1,x+4,2,z+1,"counter");
                        for(int k:new int[]{0,1,3,4})put(x+k,4,z+1,"glass");
                        if(bay==0)snacks(x+4,z+3);
                    }
                }
            }
            for(int x=6;x<=9;x++)put(x,6,6,"blue");
            put(7,6,6,switch(v){case 2->"beds";case 3,4->"stock";case 5->"cafe";case 6->"checkout";default->"chairs";});
            box(6,7,6,6,8,6,"beam");box(9,7,6,9,8,6,"beam");
            if(gate){
                for(int x=6;x<=10;x++)for(int y=1;y<=4;y++)
                    set(x,y,3,x==6||x==10||y==4?state("exit"):block("scp_3008").defaultBlockState());
            }
        }
    }
    private static void notify(ServerPlayer p,String key,float volume){
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
            Facility.FX.get("ld_"+key),SoundSource.AMBIENT,p.getX(),p.getY(),p.getZ(),volume,1,p.getRandom().nextLong()));
    }
    static void approach(ServerPlayer player,BlockPos pos){
        var n=Profile.of(player);var level=player.level();
        if(level.dimension()!=Level.OVERWORLD||n.getLongOr("warm3008",0)>level.getGameTime())return;
        var dest=level.getServer().getLevel(Expeditions.SHOP);
        if(dest==null)return;
        n.putLong("warm3008",level.getGameTime()+80);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)
            dest.getChunkSource().getChunkFuture(x,z,net.minecraft.world.level.chunk.status.ChunkStatus.FULL,true);
    }
    static void visit(ServerPlayer player,net.minecraft.nbt.CompoundTag n){
        var l=player.level();boolean day=open(l);
        if(!n.contains("storeDay")||n.getBooleanOr("storeDay",false)!=day){
            n.putBoolean("storeDay",day);
            Profile.say(player,day?"§eМагазин открыт. Приятных покупок!":"§cМагазин закрывается. Пожалуйста, пройдите к выходу.");
            notify(player,day?"store_open":"store_close",1);
        }
        if(player.tickCount%360==0)notify(player,"store_hum",.55f);
        var c=player.chunkPosition();
        if(player.tickCount%20!=0&&n.getLongOr("storeChunk",Long.MIN_VALUE)==c.toLong())return;
        n.putLong("storeChunk",c.toLong());
        for(int x=c.x-2;x<=c.x+2;x++)for(int z=c.z-2;z<=c.z+2;z++){
            if(!l.hasChunk(x,z))continue;
            var base=new BlockPos(x*16,0,z*16);
            for(int i:new int[]{5,10})for(int j:new int[]{1,6,11})for(int k=0;k<3;k++){
                var pos=base.offset(i,7,j+k);var s=l.getBlockState(pos);
                if(s.getBlock() instanceof Strip&&s.getValue(BlockStateProperties.LIT)!=day)l.setBlock(pos,s.cycle(BlockStateProperties.LIT),2);
            }
            if(Math.abs(x)+Math.abs(z)==1)for(var dir:Direction.Plane.HORIZONTAL){
                if(dir.getStepX()!=x||dir.getStepZ()!=z)continue;
                for(var cell:AISLE)if(cell.block().equals("light")){
                    var pos=threshold(dir).relative(dir,cell.z()).relative(dir.getClockWise(),cell.x()).above(cell.y());
                    var s=l.getBlockState(pos);
                    if(s.getBlock() instanceof Strip&&s.getValue(BlockStateProperties.LIT)!=day)l.setBlock(pos,s.cycle(BlockStateProperties.LIT),2);
                }
            }
            if(Math.floorMod(3*x+z,5)!=0)continue;
            var spawn=base.offset(2,0,7);
            if(!l.isEmptyBlock(spawn)||!l.isEmptyBlock(spawn.above())||!l.isEmptyBlock(spawn.above(2)))continue;
            if(!l.getEntitiesOfClass(Specimen.class,new AABB(spawn).inflate(20,8,20),m->m.kind.equals("employee")).isEmpty())continue;
            if(l.getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL)continue;
            if(l.getNearestPlayer(spawn.getX(),0,spawn.getZ(),5,false)==null)Specimen.spawn(l,spawn,"employee",false);
        }
    }
}

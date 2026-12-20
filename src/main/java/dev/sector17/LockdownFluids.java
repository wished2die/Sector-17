package dev.sector17;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.registries.*;

final class LockdownFluids {
    static final DeferredRegister<FluidType> TYPES=DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES,Sector.ID);
    static final DeferredRegister<Fluid> FLUIDS=DeferredRegister.create(Registries.FLUID,Sector.ID);
    static final Map<String,LockdownFluids> ALL=new LinkedHashMap<>();
    final String key,still,flow;
    final DeferredHolder<FluidType,FluidType> type;
    final DeferredHolder<Fluid,BaseFlowingFluid.Source> source;
    final DeferredHolder<Fluid,BaseFlowingFluid.Flowing> flowing;
    final DeferredBlock<Pool> block;
    final DeferredItem<BucketItem> bucket;

    static void register(IEventBus bus){
        new LockdownFluids("fountain_of_youth_liquid","water","flowing");
        new LockdownFluids("spider_fluid","spider","flowing");
        new LockdownFluids("red_liquid","red_fluid","flowing");
        new LockdownFluids("swamp_water","811_swamp_water","flow");
        new LockdownFluids("h_cl_fluid","hydrochloric_acid","flow");
        TYPES.register(bus);FLUIDS.register(bus);
    }
    private LockdownFluids(String key,String texture,String suffix){
        this.key=key;still=texture+"_still";flow=texture+"_"+suffix;
        String id="ld_"+key;
        type=TYPES.register(id,()->new FluidType(FluidType.Properties.create().canSwim(true).canDrown(true)
            .canExtinguish(true).canConvertToSource(key.equals("red_liquid"))));
        source=FLUIDS.register(id,()->new BaseFlowingFluid.Source(properties()));
        flowing=FLUIDS.register("flowing_"+id,()->new BaseFlowingFluid.Flowing(properties()));
        block=Sector.BLOCKS.registerBlock(id,p->new Pool(source.get(),p,key));
        bucket=Sector.ITEMS.registerItem(id+"_bucket",p->new BucketItem(source.get(),p.stacksTo(1).craftRemainder(Items.BUCKET)));
        Sector.items.put(id+"_bucket",bucket);
        ALL.put(key,this);
    }
    private BaseFlowingFluid.Properties properties(){
        return new BaseFlowingFluid.Properties(type,source,flowing).bucket(bucket).block(block).tickRate(5).explosionResistance(100);
    }
    static final class Pool extends LiquidBlock {
        private final String key;
        Pool(FlowingFluid fluid,Properties properties,String key){
            super(fluid,properties.mapColor(MapColor.WATER).replaceable().noCollision().strength(100)
                .pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY));
            this.key=key;
        }
        @Override protected void entityInside(BlockState s,Level level,BlockPos pos,Entity entity,InsideBlockEffectApplier effects,boolean moving){
            super.entityInside(s,level,pos,entity,effects,moving);
            if(!(level instanceof ServerLevel server)||entity.isSpectator())return;
            if(key.equals("h_cl_fluid")){
                if(entity instanceof Specimen scp&&scp.kind.equals("ld_scp682"))return;
                if(entity instanceof LivingEntity living&&living.getItemBySlot(EquipmentSlot.CHEST).is(Lockdown.get("hazard_suit")))return;
                entity.hurtServer(server,level.damageSources().magic(),3);
            }else if(key.equals("fountain_of_youth_liquid")&&entity instanceof Player player){
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION,72000,3));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,72000,3));
            }
        }
        @Override protected void onPlace(BlockState state,Level level,BlockPos pos,BlockState prior,boolean moving){
            super.onPlace(state,level,pos,prior,moving);
            if(key.equals("red_liquid")&&state.getValue(LEVEL)==0&&level instanceof ServerLevel l)
                l.scheduleTick(pos,this,12000);
        }
        @Override protected void tick(BlockState state,ServerLevel l,BlockPos pos,RandomSource random){
            if(!key.equals("red_liquid")||state.getValue(LEVEL)!=0)return;
            l.scheduleTick(pos,this,12000);
            if(!l.isEmptyBlock(pos.above()))return;
            for(var side:Direction.Plane.HORIZONTAL)if(!l.getBlockState(pos.relative(side)).is(this))return;
            var pool=new LinkedHashSet<BlockPos>();var queue=new ArrayDeque<BlockPos>();
            pool.add(pos);queue.add(pos);
            while(!queue.isEmpty()&&pool.size()<64){
                var current=queue.remove();
                for(var dir:Direction.Plane.HORIZONTAL){
                    var next=current.relative(dir);
                    if(!l.hasChunkAt(next))continue;
                    var neighbor=l.getBlockState(next);
                    if(neighbor.is(this)&&neighbor.getValue(LEVEL)==0&&pool.add(next))queue.add(next);
                }
            }
            if(pool.size()<64)return;
            var nearby=l.getEntitiesOfClass(Specimen.class,new AABB(pos).inflate(160,80,160),m->m.kind.startsWith("ld_scp_354_"));
            if(nearby.stream().anyMatch(m->m.tickCount<12000))return;
            String kind="ld_scp_354_"+List.of(15,16,18,14,3,4).get(random.nextInt(6));
            if(nearby.stream().noneMatch(m->m.kind.equals(kind)))Specimen.spawn(l,pos,kind,true);
        }
    }
}

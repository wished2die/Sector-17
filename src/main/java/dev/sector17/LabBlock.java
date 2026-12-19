package dev.sector17;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

final class LabBlock extends Block {
    static final net.minecraft.world.level.block.state.properties.BooleanProperty ACTIVE =
        net.minecraft.world.level.block.state.properties.BooleanProperty.create("active");
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        builder.add(ACTIVE);
    }
    final String key;
    final boolean camera;
    final int topic;
    LabBlock(String name, BlockBehaviour.Properties properties) {
        super((name.equals("scp_077")?properties.randomTicks():properties).strength(name.startsWith("scp_")?-1:3.5f,100)
            .noOcclusion().sound(SoundType.METAL).lightLevel(s -> name.startsWith("station") ? 8 :
            name.equals("scp_3008") || name.equals("scp_159") ? 11 : 0));
        registerDefaultState(stateDefinition.any().setValue(ACTIVE,false));
        key = name;
        camera = key.startsWith("camera_");
        topic = Arrays.asList(Sector.TOPICS).indexOf(key.substring(key.indexOf('_')+1));
    }
    static void vapor(ServerLevel l, BlockPos pos) {
        l.sendParticles(net.minecraft.core.particles.ParticleTypes.SNEEZE,pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,50,2,.8,2,.05);
        for(var p:l.getEntitiesOfClass(ServerPlayer.class,new net.minecraft.world.phys.AABB(pos).inflate(5)))
            if(!p.isCreative()) Profile.of(p).putBoolean("plague",true);
    }
    @Override protected void randomTick(BlockState s,ServerLevel l,BlockPos pos,net.minecraft.util.RandomSource rnd) {
        if(key.equals("scp_077") && !s.getValue(ACTIVE)) vapor(l,pos);
    }
    @Override protected void tick(BlockState s,ServerLevel l,BlockPos pos,net.minecraft.util.RandomSource rnd) {
        if (!s.getValue(ACTIVE)) return;
        if(key.equals("scp_077")) l.setBlockAndUpdate(pos,s.setValue(ACTIVE,false));
        if(key.equals("scp_159")) {
            for(var mob:l.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,new net.minecraft.world.phys.AABB(pos).inflate(5))) {
                mob.knockback(.75,pos.getX()+.5-mob.getX(),pos.getZ()+.5-mob.getZ());
                mob.getNavigation().stop();
            }
            l.scheduleTick(pos,this,4);
        }
    }
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
        if (camera) return Block.box(2,5,2,14,16,14);
        if (key.equals("scp_183") || key.equals("scp_301")) return Block.box(0,0,0,16,2,16);
        if (key.equals("scp_094")) return Block.box(2,2,2,14,14,14);
        return Shapes.block();
    }
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext ctx) {
        if (key.equals("scp_094") || key.equals("scp_183") || key.equals("scp_301")) return Shapes.empty();
        return getShape(s,l,pos,ctx);
    }
    @Override protected void entityInside(BlockState s, Level l, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean inside) {
        if (l.isClientSide()) return;
        if (key.equals("scp_094")) {
            if (entity instanceof ItemEntity) entity.discard();
            if (entity instanceof LivingEntity v) v.hurtServer((ServerLevel)l,v.damageSources().fellOutOfWorld(),8);
        }
        if (key.equals("scp_183") && entity instanceof LivingEntity v && !v.isShiftKeyDown())
            v.hurtServer((ServerLevel)l,v.damageSources().cactus(),4);
        if (key.equals("scp_301") && entity instanceof ServerPlayer p && Profile.of(p).getIntOr("machine",0)==0)
            Anomalies.delay(p);
    }
    protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p && !p.isSpectator()) {
            if (camera) Profile.tip(p,topic<0?"Архив изъят":"Удерживайте G · извлечь запись");
            else if (topic>=0) {
                if (Profile.of(p).getBooleanOr("tech"+topic,false)) Link.send(p,3);
                else Profile.tip(p,"Удерживайте G · "+Sector.NAMES[topic]);
            } else Anomalies.use(p,pos,key.substring(4));
        }
        return InteractionResult.SUCCESS;
    }
}

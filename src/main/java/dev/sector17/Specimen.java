package dev.sector17;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class Specimen extends Monster {
    final String kind;
    private boolean frozen;
    static Specimen spawn(ServerLevel level,BlockPos pos,String kind,boolean keep){
        var holder=Sector.mobs.get(kind);
        if(holder==null)return null;
        var mob=holder.get().create(level,EntitySpawnReason.EVENT);
        if(mob==null)return null;
        mob.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
        if(keep)mob.setPersistenceRequired();
        return level.noCollision(mob)&&level.addFreshEntity(mob)?mob:null;
    }
    private Player provoker;
    private int pursuitDelay;
    Specimen(EntityType<? extends Monster> type, Level level, String kind) {
        super(type,level);
        this.kind = kind;
        xpReward = 10;
    }
    protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1.1,false));
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.75));
        goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,10));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound() {
        return kind != null && kind.startsWith("ld_") ? LockdownAI.ambient(this) : super.getAmbientSound();
    }

    boolean observedBy(Player p) {
        if (p.isSpectator() || !p.isAlive() || distanceToSqr(p)>40000 || Profile.of(p).getIntOr("blink",0)>0) return false;
        Vec3 v = getEyePosition().subtract(p.getEyePosition()).normalize();
        return p.getLookAngle().dot(v)>.69 && p.hasLineOfSight(this);
    }
    boolean seesFace(Player p) {
        if (p.isCreative() || !observedBy(p)) return false;
        Vec3 toEyes = getEyePosition().subtract(p.getEyePosition());
        Vec3 forward = Vec3.directionFromRotation(getXRot(),getYHeadRot());
        if (forward.dot(toEyes.normalize()) >= -.5) return false;
        Vec3 face = toEyes.add(forward.scale(.24));
        Vec3 look = p.getLookAngle();
        double depth = face.dot(look);
        return depth>0 && face.subtract(look.scale(depth)).lengthSqr() <= Math.pow(.27 + depth*.026,2);
    }
    private void updateProvoker() {
        var world=(ServerLevel)level();
        var state=getPersistentData();
        if(provoker==null && state.contains("watcher")){
            var id=java.util.UUID.fromString(state.getStringOr("watcher",""));
            provoker=world.getPlayerByUUID(id);
            if(provoker==null)return;
            pursuitDelay=state.getIntOr("cry",0);
        }
        if(provoker!=null && (!provoker.isAlive() || provoker.isRemoved() || provoker.level()!=world || provoker.isCreative() || provoker.isSpectator())){
            provoker=null;
            state.remove("watcher");
            pursuitDelay=0;
            setTarget(null);
            setSprinting(false);
            setShiftKeyDown(false);
            getNavigation().stop();
        }
        if(provoker==null){
            for(Player p:world.players())if(distanceToSqr(p)<96*96 && seesFace(p)){
                provoker=p;
                state.putString("watcher",p.getStringUUID());
                setPersistenceRequired();
                pursuitDelay=240;
                setShiftKeyDown(true);
                break;
            }
        }
        if(provoker==null)return;
        if(pursuitDelay>0){
            if(pursuitDelay%40==0){
                playSound(net.minecraft.sounds.SoundEvents.GHAST_AMBIENT,1.8f,.55f);
                Profile.tip(provoker,"§c096   /   слышен плач · "+pursuitDelay/20+" с");
            }
            state.putInt("cry",--pursuitDelay);
            if(pursuitDelay>0)return;
            playSound(net.minecraft.sounds.SoundEvents.ENDERMAN_SCREAM,2f,.75f);
        }
        setShiftKeyDown(false);
        setSprinting(true);
        setTarget(provoker);
        if(tickCount%5==0){
            if(horizontalCollision || getNavigation().isDone()){
                // Only open a closed containment door. Never remove terrain or player builds.
                for(var pos:BlockPos.betweenClosed(blockPosition().offset(-1,0,-1),blockPosition().offset(1,0,1))){
                    var door=world.getBlockState(pos);
                    if(door.is(net.minecraft.world.level.block.Blocks.IRON_DOOR))
                        ((net.minecraft.world.level.block.DoorBlock)door.getBlock()).setOpen(this,world,door,pos,true);
                }
            }
            getNavigation().moveTo(provoker,2.1);
        }
        if(distanceToSqr(provoker)<3.25 && hasLineOfSight(provoker)){
            provoker.kill(world);
        }
    }
    boolean open() {
        long t = level().getDayTime()%24000;
        return t < 13000 || t > 23000;
    }
    public boolean canAttack(LivingEntity who) {
        if (LockdownAI.passive(kind)) return false;
        if ("echo".equals(kind))return who==provoker && pursuitDelay==0 && super.canAttack(who);
        return validTarget(who);
    }
    private boolean validTarget(LivingEntity who) {
        if ("employee".equals(kind) && open()) return false;
        if ("orderly".equals(kind) && who instanceof Player p && getLastHurtByMob()!=p
                && !Profile.of(p).getBooleanOr("plague",false))return false;
        if (who instanceof Player p && Profile.of(p).getIntOr("hidden",0)>0) return false;
        return super.canAttack(who);
    }
    public boolean isEffectiveAi() { return !frozen && super.isEffectiveAi(); }
    public boolean isPushable() { return !frozen && super.isPushable(); }
    public void tick() {
        if (!level().isClientSide()) {
            if (kind.startsWith("ld_")) LockdownAI.tick(this);
            if (kind.equals("echo")) updateProvoker();
            frozen = pursuitDelay>0 || (kind.equals("sentinel") && level().players().stream().anyMatch(this::observedBy));
            if (frozen) {
                getNavigation().stop();
                setDeltaMovement(0,Math.min(0,getDeltaMovement().y),0);
                setZza(0); setXxa(0);
            }
            if (getTarget()!=null && !canAttack(getTarget())) setTarget(null);
            if (kind.equals("shade") && tickCount%10==0 && level().getMaxLocalRawBrightness(blockPosition())>=11) {
                hurtServer((ServerLevel)level(),damageSources().magic(),3);
            }
            if (kind.equals("swarm") && tickCount>600) discard();
        }
        super.tick();
    }
    @Override public boolean doHurtTarget(ServerLevel level, Entity entity) {
        if(!frozen && entity instanceof ServerPlayer target && canAttack(target) && (kind.equals("echo")||kind.equals("sentinel")) && hasLineOfSight(target)){target.kill(level);return true;}
        if(!frozen && kind.equals("orderly") && entity instanceof ServerPlayer target && canAttack(target) && hasLineOfSight(target)){
            target.kill(level);
            return true;
        }
        if (frozen || !(entity instanceof LivingEntity victim) || !canAttack(victim) || !super.doHurtTarget(level,entity)) return false;
        if (entity instanceof ServerPlayer p) {
            switch(kind) {
                case "shade" -> { p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,100)); Integration.injury(p,true); }

                case "employee" -> {Integration.injury(p,false); Profile.tip(p,"§eМагазин закрыт. Пройдите к выходу.");}
                case "swarm" -> p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,45));
            }
        }
        return true;
    }
}

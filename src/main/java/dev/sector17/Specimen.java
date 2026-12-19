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
    private Player provoker;
    private int pursuitDelay;
    Specimen(EntityType<? extends Monster> type, Level level, String kind) {
        super(type,level);
        this.kind = kind;
        xpReward = 10;
    }
    static Specimen spawn(ServerLevel l, BlockPos pos, String kind, boolean keep) {
        Specimen m = Sector.mobs.get(kind).get().create(l,EntitySpawnReason.EVENT);
        if (m!=null) {
            m.snapTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);
            if (keep) m.setPersistenceRequired();
            if (l.noCollision(m)) l.addFreshEntity(m);
            else return null;
        }
        return m;
    }
    protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1.1,false));
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.75));
        goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,10));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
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
        return depth>0 && face.subtract(look.scale(depth)).lengthSqr() <= .22*.22;
    }
    private void updateProvoker() {
        double range = getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.FOLLOW_RANGE);
        if (provoker!=null && (provoker.level()!=level() || !provoker.isAlive()
                || !validTarget(provoker) || distanceToSqr(provoker)>range*range)) {
            provoker=null;
            pursuitDelay=0;
            setTarget(null);
            getNavigation().stop();
        }
        if (provoker!=null) {
            if (pursuitDelay>0 && --pursuitDelay==0) setTarget(provoker);
            return;
        }
        for (Player p : level().players()) {
            if (distanceToSqr(p)>range*range || !seesFace(p)) continue;
            if (validTarget(p)) {
                provoker=p;
                pursuitDelay=60*20;
                return;
            }
        }
    }
    boolean open() {
        long t = level().getDayTime()%24000;
        return t < 13000 || t > 23000;
    }
    public boolean canAttack(LivingEntity who) {
        if ("echo".equals(kind) && (provoker==null || who!=provoker || pursuitDelay>0)) return false;
        return validTarget(who);
    }
    private boolean validTarget(LivingEntity who) {
        if ("employee".equals(kind) && open()) return false;
        if (who instanceof Player p && Profile.of(p).getIntOr("hidden",0)>0) return false;
        return super.canAttack(who);
    }
    public boolean isEffectiveAi() { return !frozen && super.isEffectiveAi(); }
    public boolean isPushable() { return !frozen && super.isPushable(); }
    public void tick() {
        if (!level().isClientSide()) {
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
        if (frozen || !(entity instanceof LivingEntity victim) || !canAttack(victim) || !super.doHurtTarget(level,entity)) return false;
        if (entity instanceof ServerPlayer p) {
            switch(kind) {
                case "orderly" -> {
                    Profile.of(p).putBoolean("plague",true);
                    Profile.tip(p,"§2Чума · найдите сыворотку");
                }
                case "shade" -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,100));
                case "echo" -> heal(2);
                case "employee" -> Profile.tip(p,"§eМагазин закрыт. Пройдите к выходу.");
                case "swarm" -> p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,45));
            }
        }
        return true;
    }
}

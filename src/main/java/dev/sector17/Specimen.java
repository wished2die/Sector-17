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
    int rabbitCooldown=100;
    private boolean frozen;
    @Override protected net.minecraft.world.InteractionResult mobInteract(Player player,net.minecraft.world.InteractionHand hand){
        if(kind.equals("ld_omnivorous_rabbit")&&player.getItemInHand(hand).is(net.minecraft.world.item.Items.CARROT)){
            rabbitCooldown=1000;
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        return super.mobInteract(player,hand);
    }
    private Player provoker;
    private int pursuitDelay,rageSound;
    static final int CRY_TIME=29*20;
    boolean isResting096(){
        return tickCount>15 && !isShiftKeyDown() && !isSprinting()
            && (level().isClientSide()?walkAnimation.speed()<.03f:getNavigation().isDone()&&getDeltaMovement().horizontalDistanceSqr()<.0001);
    }
    Specimen(EntityType<? extends Monster> type, Level level, String kind) {
        super(type,level);
        this.kind = kind;
        xpReward = 10;
        var stats=Lockdown.STATS.get(kind);
        if(!LockdownAI.passive(kind)&&!kind.equals("ld_scp2521")){
            goalSelector.addGoal(2,new MeleeAttackGoal(this,stats==null?1.1:stats.melee(),stats!=null&&stats.pursue()));
            targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
        }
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
        goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.75));
        goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,10));
    }
    boolean observedBy(Player p) {
        if (p.isSpectator() || !p.isAlive() || distanceToSqr(p)>40000 || Profile.of(p).getIntOr("blink",0)>0) return false;
        Vec3 v = getEyePosition().subtract(p.getEyePosition()).normalize();
        return p.getLookAngle().dot(v)>.69 && p.hasLineOfSight(this);
    }
    boolean seesFace(Player p) {
        if(p.isCreative()||p.isSpectator()||!p.isAlive()||Profile.of(p).getIntOr("blink",0)>0)return false;
        Vec3 eyes=isResting096()?position().add(0,1.1875,0):getEyePosition();
        Vec3 toEyes=eyes.subtract(p.getEyePosition());
        Vec3 direction=toEyes.normalize();
        if(Vec3.directionFromRotation(getXRot(),getYHeadRot()).dot(direction)>=-.5)return false;
        if(p.getLookAngle().dot(direction)<=.999)return false;
        if(p.hasLineOfSight(this))return true;
        for(double dist=0;dist<toEyes.length();dist+=.25){
            var b=level().getBlockState(BlockPos.containing(p.getEyePosition().add(direction.scale(dist))));
            if(!b.isAir()&&!b.is(net.minecraft.world.level.block.Blocks.GLASS)&&!b.is(net.minecraft.world.level.block.Blocks.GLASS_PANE)
                 &&!(b.getBlock() instanceof net.minecraft.world.level.block.StainedGlassBlock)
                 &&!(b.getBlock() instanceof net.minecraft.world.level.block.StainedGlassPaneBlock)
                 &&!b.getCollisionShape(level(),BlockPos.containing(p.getEyePosition().add(direction.scale(dist)))).isEmpty())return false;
        }
        return true;
    }
    private void updateProvoker() {
        var world=(ServerLevel)level();
        var state=getPersistentData();
        if(getHealth()<getMaxHealth()&&!hasEffect(MobEffects.REGENERATION))
            addEffect(new MobEffectInstance(MobEffects.REGENERATION,60,2,false,false));
        var watched=new java.util.ArrayList<Player>();
        for(Player p:world.players()){
            String key="seen096_"+p.getStringUUID();
            if(!p.isAlive()||p.isCreative()||p.isSpectator()){state.remove(key);continue;}
            if(state.contains(key)||p.getStringUUID().equals(state.getStringOr("watcher",""))
                    ||distanceToSqr(p)<10000&&seesFace(p)){
                state.putBoolean(key,true);watched.add(p);
            }
        }
        if(provoker!=null&&!watched.contains(provoker))state.remove("seen096_"+provoker.getStringUUID());
        provoker=watched.stream().min(java.util.Comparator.comparingDouble(p->distanceToSqr(p))).orElse(null);
        if(provoker==null){
            if(state.contains("watcher")){
                state.remove("watcher");state.remove("cry");
                pursuitDelay=0;setTarget(null);setSprinting(false);setShiftKeyDown(false);getNavigation().stop();
            }
            return;
        }
        if(!state.contains("watcher")){
            setPersistenceRequired();state.putInt("cry",CRY_TIME);
            playSound(Lockdown.sound("shyguy_anger"),1,1);
        }
        state.putString("watcher",provoker.getStringUUID());
        pursuitDelay=state.getIntOr("cry",0);
        setShiftKeyDown(pursuitDelay>0);
        if(pursuitDelay>0){
            state.putInt("cry",--pursuitDelay);
            if(pursuitDelay>0)return;
            rageSound=0;
        }
        setShiftKeyDown(false);
        setSprinting(true);
        if(--rageSound<=0&&getDeltaMovement().horizontalDistanceSqr()>.0001){
            playSound(Lockdown.sound("shyguy_raging"),1,1);rageSound=220;
        }
        setTarget(provoker);
        if(tickCount%5==0){
            if(horizontalCollision || getNavigation().isDone()){
                if(world.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING)){
                    var front=blockPosition().relative(getDirection());
                    for(var pos:java.util.List.of(front,front.above())){
                        var door=world.getBlockState(pos);
                        var block=door.getBlock();
                        if(block instanceof LockdownBlock.Gate||door.is(net.minecraft.world.level.block.Blocks.IRON_DOOR)
                            ||door.is(net.minecraft.tags.BlockTags.WOODEN_DOORS)||door.is(net.minecraft.world.level.block.Blocks.GLASS)
                            ||door.is(net.minecraft.world.level.block.Blocks.GLASS_PANE)
                            ||block instanceof net.minecraft.world.level.block.StainedGlassBlock
                            ||block instanceof net.minecraft.world.level.block.StainedGlassPaneBlock)
                            world.destroyBlock(pos,true,this);
                    }
                }
            }
            getNavigation().moveTo(provoker,2.0);
        }

    }
    @Override public void knockback(double strength,double x,double z){
        super.knockback("echo".equals(kind)?strength/(isSprinting()||isShiftKeyDown()?4:2):strength,x,z);
    }
    boolean open() {
        return Store.open(level());
    }
    @Override public void setTarget(LivingEntity target){
        if("orderly".equals(kind)&&target instanceof ServerPlayer player&&target!=getTarget())
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("scp.plague.doctor.talk"+(1+getRandom().nextInt(5))));
        super.setTarget(target);
    }
    public boolean canAttack(LivingEntity who) {
        if(LockdownAI.passive(kind))return false;
        if ("echo".equals(kind))return who==provoker && pursuitDelay==0 && super.canAttack(who);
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
            boolean sedated=getPersistentData().getLongOr("ldSedated",0)>level().getGameTime();
            if(kind.equals("ld_plague_zombie"))setShiftKeyDown(getPersistentData().getLongOr("riseUntil",0)>level().getGameTime());
            if(kind.equals("employee")){
                if(open()&&getTarget()!=null){setTarget(null);getNavigation().stop();}
                if(!open()&&getTarget() instanceof ServerPlayer customer&&tickCount%140==0){
                    playSound(Lockdown.sound("staff_call"),1,.95f);
                    Profile.tip(customer,"§eМагазин закрыт. Пожалуйста, пройдите к выходу.");
                }
            }
            if(!sedated&&kind.startsWith("ld_"))LockdownAI.tick(this);
            if (!sedated&&kind.equals("echo")) updateProvoker();
            frozen = sedated || (kind.equals("ld_plague_zombie")&&isShiftKeyDown()) || pursuitDelay>0 || (kind.equals("sentinel") && (level().players().stream().anyMatch(this::observedBy)
                || !level().getEntitiesOfClass(Specimen.class,getBoundingBox().inflate(12),
                    m->m.kind.equals("ld_eye_pod")&&m.isAlive()&&m.hasLineOfSight(this)).isEmpty()));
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
    static Specimen reanimate(ServerLevel level,LivingEntity target){
        var patient=Sector.mobs.get("ld_plague_zombie").get().create(level,EntitySpawnReason.CONVERSION);
        if(patient==null)return null;
        patient.snapTo(target.position(),target.getYRot(),0);
        patient.setPersistenceRequired();
        patient.setShiftKeyDown(true);
        patient.getPersistentData().putLong("riseUntil",level.getGameTime()+34);
        patient.getPersistentData().putBoolean("reanimated",true);
        patient.getPersistentData().putString("patient",target.getStringUUID());
        if(!level.addFreshEntity(patient))return null;
        patient.playSound(Lockdown.sound("patient_rise"),1,1);
        return patient;
    }
    @Override public boolean doHurtTarget(ServerLevel level, Entity entity) {
        if(kind.equals("sentinel")&&!hasLineOfSight(entity))return false;
        if(kind.equals("orderly")&&!hasLineOfSight(entity))return false;
        if (frozen || !(entity instanceof LivingEntity victim) || !canAttack(victim) || !super.doHurtTarget(level,entity)) return false;
        if(kind.equals("orderly")){
            if(victim.isAlive())victim.addEffect(new MobEffectInstance(MobEffects.POISON,600),this);
            else if(victim instanceof ServerPlayer)reanimate(level,victim);
        }
        if(kind.equals("sentinel")&&!victim.isAlive())playSound(Lockdown.sound("sculpture_neck_snap"),1,1);
        if(kind.equals("ld_plague_zombie"))playSound(Lockdown.sound("patient_strike"),1,.9f+getRandom().nextFloat()*.2f);
        if (entity instanceof ServerPlayer p) {
            switch(kind) {
                case "ld_old_man" -> LockdownRooms.pocket(p);
                case "ld_plague_zombie","ld_scp020zombie" -> Profile.of(p).putBoolean("plague",true);
                case "ld_scp966" -> p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,300));
                case "ld_ice_spider","ld_scp059_blizzard" -> {p.setTicksFrozen(230);p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,150,1));}
                case "ld_shadow_spider","ld_swamp_woman","ld_scp098" -> p.addEffect(new MobEffectInstance(MobEffects.POISON,100));
                case "ld_scp087-1","ld_cowbell_entity","ld_with_many_voices" -> p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,120));
                case "shade" -> { p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,100)); Integration.injury(p,true); }

                case "employee" -> {Integration.injury(p,false); Profile.tip(p,"§eМагазин закрыт. Пройдите к выходу.");}
                case "swarm" -> p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,45));
            }
        }
        return true;
    }
    @Override public boolean hurtServer(ServerLevel level,net.minecraft.world.damagesource.DamageSource source,float damage){
        if("orderly".equals(kind)&&source.getEntity() instanceof ServerPlayer p&&!p.isCreative())
            p.sendSystemMessage(net.minecraft.network.chat.Component.translatable("scp.plague.doctor.attacked"+(1+getRandom().nextInt(2))));
        if(!source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)){
            if("ld_scp2521".equals(kind)&&source.getEntity()!=null)return false;
            if("sentinel".equals(kind)){
                if(!(source.getEntity() instanceof Player p))return false;
                var tool=p.getMainHandItem();
                if(!tool.is(net.minecraft.tags.ItemTags.PICKAXES)
                    ||!tool.isCorrectToolForDrops(net.minecraft.world.level.block.Blocks.OBSIDIAN.defaultBlockState()))return false;
            }
        }
        return super.hurtServer(level,source,damage);
    }
    @Override protected void playStepSound(BlockPos pos,net.minecraft.world.level.block.state.BlockState state){
        if("ld_plague_zombie".equals(kind))playSound(Lockdown.sound("patient_step"),.5f,.9f+getRandom().nextFloat()*.2f);
        else if("sentinel".equals(kind))playSound(Lockdown.sound("sculpture_move"),1,.8f);
        else super.playStepSound(pos,state);
    }
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source){
        if("ld_plague_zombie".equals(kind))return Lockdown.sound("patient_hurt");
        return "sentinel".equals(kind)?Lockdown.sound("sculpture_hurt"):super.getHurtSound(source);
    }
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){
        if("ld_plague_zombie".equals(kind))return Lockdown.sound("patient_end");
        return "sentinel".equals(kind)?Lockdown.sound("sculpture_death"):super.getDeathSound();
    }
    @Override public int getAmbientSoundInterval(){return "echo".equals(kind)?700:super.getAmbientSoundInterval();}
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){return LockdownAI.ambient(this);}
}

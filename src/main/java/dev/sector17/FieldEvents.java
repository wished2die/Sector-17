package dev.sector17;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import static dev.sector17.Profile.*;

public final class FieldEvents {
    @SubscribeEvent
    public void stairwell(net.neoforged.neoforge.event.level.BlockEvent.EntityPlaceEvent event){
        if(event.getEntity() instanceof Player p&&!p.isCreative()
            &&event.getPlacedAgainst().getBlock() instanceof LockdownBlock block
            &&java.util.Set.of("platform087","wall087","fence087","stairs087").contains(block.key))event.setCanceled(true);
    }
    @SubscribeEvent
    public void chat(net.neoforged.neoforge.event.ServerChatEvent event){
        var p=event.getPlayer();
        if(p.isCreative()||p.isSpectator()||!p.isAlive()||Boolean.getBoolean("scpsurvival.disable2521Chat")
            ||!LockdownAI.mentions2521(event.getRawText()))return;
        if(!p.level().getEntitiesOfClass(Specimen.class,p.getBoundingBox().inflate(32),
            m->m.kind.equals("ld_scp2521")&&m.getTarget()==p).isEmpty())return;
        var mob=Sector.mobs.get("ld_scp2521").get().create(p.level(),EntitySpawnReason.EVENT);
        if(mob==null)return;
        var at=p.position().subtract(p.getLookAngle().multiply(1,0,1));
        mob.snapTo(at.x,at.y,at.z,p.getYRot(),0);
        mob.setTarget(p);
        if(p.level().addFreshEntity(mob)){
            say(p,"You've said something you shouldn't have...");
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,300,1,true,false));
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,300,255,true,false));
        }
    }
    @SubscribeEvent
    public void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sector17")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("xp")
                .executes(ctx -> grantXp(ctx.getSource().getPlayerOrException(),100))
                .then(Commands.argument("amount",IntegerArgumentType.integer(1,1_000_000))
                    .executes(ctx -> grantXp(ctx.getSource().getPlayerOrException(),
                        IntegerArgumentType.getInteger(ctx,"amount"))))));
    }

    private static int grantXp(ServerPlayer p, int amount) {
        earn(p,amount);
        Link.send(p,0);
        say(p,"Получено опыта: "+amount+". Прогресс: "+of(p).getIntOr("xp",0)+"/100");
        return 1;
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            var n = of(p);
            if (!n.getBooleanOr("joined",false)) {
                n.putBoolean("joined",true);
                give(p,new ItemStack(Sector.item("guide")));
                give(p,new ItemStack(Sector.item("bandage"),2));
                say(p,"§bСектор 17 §7/ §fВыберите происхождение в Origins. J — навыки, K — планшет. ПКМ со справочником — инструкция.");
            }
            clearInput(n);
            updateStats(p,n);
            Link.send(p,0);
        }
    }

    static void give(ServerPlayer p, ItemStack stack) {
        if (!p.addItem(stack)) p.drop(stack,false);
    }

    @SubscribeEvent
    public void clone(PlayerEvent.Clone e) {
        var n = of(e.getOriginal()).copy();
        if (e.isWasDeath()) {
            for (String flag : TIMERS) n.remove(flag);
            for (String key : BODIES) n.remove(key);
            for (String key : new String[]{"plague","heart","failure","tired","near","sleep","travel"}) n.remove(key);
            n.putInt("stamina",stamina(n));
            n.putInt("energy",energy(n));
        }
        clearInput(n);
        e.getEntity().getPersistentData().put(Sector.ID,n);
    }
    static void clearInput(CompoundTag n) {
        for (String key : new String[]{"scan","hold","source","lock","near","blink","eye","finding"}) n.remove(key);
    }
    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            updateStats(p,of(p));
            Link.send(p,0);
        }
    }
    static void input(ServerPlayer p, int key) {
        var n = of(p);
        if(key>=30000&&key<40000){LDStation.input(p,key-30000);return;}
        if (key==1) { n.putInt("hold",6); return; }
        if (key==2) { clearScan(n); return; }
        if (key==3 && n.getBooleanOr("near",false) && n.getIntOr("blink",0)==0) blink(p,n);
        if (key==4) move(p,n);
        if (key==6 && n.getBooleanOr("pulse",false) && n.getIntOr("pulseCD",0)==0 && n.getIntOr("energy",0)>=25) {
            add(n,"energy",-25);
            n.putInt("pulseCD",120-12*Talents.level(n,"frequency"));
            for (Monster m : p.level().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(9+Talents.level(n,"range")*2))) {
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING,140));
                if (p.hasLineOfSight(m)) {
                    m.knockback(1.3,p.getX()-m.getX(),p.getZ()-m.getZ());
                    m.hurtServer(p.level(),p.damageSources().playerAttack(p),stat(n,2));
                }
            }
            p.level().sendParticles(net.minecraft.core.particles.ParticleTypes.SONIC_BOOM,p.getX(),p.getY()+1,p.getZ(),1,0,0,0,0);
            p.level().playSound(null,p.blockPosition(),SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS,.6f,1.7f);
        }
        if (key>=100 && key<100+Talents.NODES.size()) Talents.buy(p,key-100);
        if(key==60||key==61||key>=10000&&key<=19999)Facility.control(p,key);
        if (key==30) Expeditions.locate(p);
        if (key>=40 && key<=46) Research.craft(p,key-40);
        if (key>=50 && key<=53) Anomalies.drink(p,key-50);
        if (key==31) Gear.dress(p);
        if (key==32) Expeditions.escape(p);
        Link.send(p,0);
    }
    static void move(ServerPlayer p, CompoundTag n) {
        if (!n.getBooleanOr("dash",false)) {tip(p,"Навык закрыт · K"); return;}
        int cost = (n.getIntOr("origin",0)==2?22:28) - Talents.level(n,"economy")*3;
        if (n.getIntOr("moveCD",0)>0 || n.getIntOr("stamina",0)<cost || !p.onGround() || p.isPassenger()) return;
        var input=p.getLastClientInput();
        int forward=(input.forward()?1:0)-(input.backward()?1:0), side=(input.right()?1:0)-(input.left()?1:0);
        var v = Vec3.directionFromRotation(0,p.getYRot()+(float)Math.toDegrees(Math.atan2(side,forward))).scale(1.45+.12*Talents.level(n,"reach"));
        p.setDeltaMovement(v.x,.18,v.z);
        p.hurtMarked = true;
        spendStamina(n,cost);
        n.putInt("moveCD",32-4*Talents.level(n,"economy"));
        n.putInt("evade",4);
        p.level().playSound(null,p.blockPosition(),SoundEvents.PLAYER_ATTACK_SWEEP,SoundSource.PLAYERS,.6f,1.25f);
    }

    static void blink(ServerPlayer p, CompoundTag n) {
        n.putInt("eye",0);
        n.putInt("blink",6);
        Link.send(p,0);
    }
    static void clearScan(CompoundTag n) {
        n.remove("hold"); n.remove("source"); n.remove("lock"); n.remove("scan");
    }
    static BlockPos target(ServerPlayer p) {
        HitResult hit = p.pick(Math.min(5,p.blockInteractionRange()),1,false);
        return hit.getType()==HitResult.Type.BLOCK ? ((BlockHitResult)hit).getBlockPos() : null;
    }
    static void scan(ServerPlayer p, CompoundTag n) {
        if (n.getIntOr("hold",0)<=0) { if (n.contains("source")) clearScan(n); return; }
        add(n,"hold",-1);
        BlockPos pos = target(p);
        if (pos==null || !(p.level().getBlockState(pos).getBlock() instanceof LabBlock b)
            || b.topic<0 || !p.level().mayInteract(p,pos)) { clearScan(n); return; }
        if(!p.level().getBlockState(pos).getValue(LabBlock.ACTIVE) && Facility.nearby(p.level(),pos)!=null){clearScan(n);tip(p,"Нет питания · B1");return;}
        if (!n.contains("source") || pos.asLong()!=n.getLongOr("source",0L)) {
            n.putLong("source",pos.asLong());
            n.putInt("scan",0);
            n.putBoolean("lock",false);
        }
        if (n.getBooleanOr("lock",false)) return;
        int goal = b.camera ? (n.getIntOr("origin",0)==3?40:60) : Math.clamp(105-stat(n,2)*5-(n.getIntOr("timefield",0)>0?25:0),60,100);
        n.putInt("duration",goal);
        if (add(n,"scan",1)>=goal) {
            n.putInt("scan",0);
            n.putBoolean("lock",true);
            Research.finish(p,pos,b);
            p.level().playSound(null,p.blockPosition(),SoundEvents.EXPERIENCE_ORB_PICKUP,SoundSource.PLAYERS,.6f,1.4f);
            Link.send(p,b.camera?0:3);
        }
    }
    @SubscribeEvent
    public void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) return;
        var n = of(p);
        if(p.tickCount%5==0) Integration.sync(p);
        Facility.update(p);
        Profile.tick(p,n);
        scan(p,n);
        if (p.tickCount%10==0) {
            boolean near = !p.level().getEntitiesOfClass(Specimen.class,p.getBoundingBox().inflate(200),
                    m -> m.kind.equals("sentinel") && m.isAlive() && m.distanceToSqr(p)<=40000).isEmpty();
            n.putBoolean("near",near);
            if (!near) n.putInt("eye",0);
        }
        if (n.getBooleanOr("near",false) && add(n,"eye",1)>=120) blink(p,n);
        Expeditions.tick(p,n);
        if(p.tickCount%2==0&&(n.contains("ldBeam")||p.isHolding(Lockdown.get("flashlight"))))LockdownItem.light(p);
        if(p.tickCount%10==0) LockdownItem.tick(p);
        if (p.tickCount%5==0 || n.getIntOr("scan",0)>0 && p.tickCount%2==0 || n.getIntOr("blink",0)==1) Link.send(p,0);
    }
    @SubscribeEvent
    public void heal(LivingHealEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && of(p).getBooleanOr("heart",false)) e.setCanceled(true);
    }
    @SubscribeEvent
    public void incoming(LivingIncomingDamageEvent e) {
        if(e.getSource().getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow
                && arrow.getPickupItemStackOrigin().is(Lockdown.get("tranq_arrow"))){
            if(e.getEntity() instanceof Mob mob && !(mob instanceof Specimen scp && scp.kind.equals("sentinel"))){
                mob.getNavigation().stop();
                mob.setTarget(null);
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,1000,9));
                mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,1000,9));
                mob.getPersistentData().putLong("ldSedated",mob.level().getGameTime()+1000);
            }
            arrow.discard();e.setCanceled(true);return;
        }
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if(e.getSource().is(DamageTypeTags.IS_PROJECTILE)&&p.getItemBySlot(EquipmentSlot.CHEST).is(Lockdown.get("arrow_proof_vest")))
            e.setAmount(e.getAmount()*.25f);
        var n = of(p);
        if (n.getIntOr("evade",0)>0 && (e.getSource().getEntity()!=null || e.getSource().is(DamageTypeTags.IS_FALL))) {
            e.setCanceled(true);
            return;
        }
        if (e.getSource().getDirectEntity() instanceof LivingEntity enemy && n.getBooleanOr("parry",false)
                && stat(n,1)>=5 && n.getIntOr("stamina",0)>=8 && p.getRandom().nextFloat()<Math.min(.5f,.045f*stat(n,1))) {
            spendStamina(n,8);
            enemy.knockback(1.1,p.getX()-enemy.getX(),p.getZ()-enemy.getZ());
            e.setCanceled(true);
            p.level().playSound(null,p.blockPosition(),SoundEvents.ANVIL_LAND,SoundSource.PLAYERS,.3f,1.8f);
            tip(p,"§bПарирование");
        }
    }
    @SubscribeEvent
    public void exposure(LivingDamageEvent.Post e){
        if(e.getEntity() instanceof ServerPlayer p && e.getNewDamage()>0 && e.getSource().getEntity() instanceof Monster attacker
                && attacker.getPersistentData().getBooleanOr("reanimated",false)){
            of(p).putBoolean("plague",true);
            tip(p,"§2Чума · нужна сыворотка");
        }
    }
    @SubscribeEvent
    public void kill(LivingDeathEvent e) {
        if (e.getSource().getEntity() instanceof ServerPlayer p && e.getEntity() instanceof Monster m) {
            earn(p,m instanceof Specimen ? 40 : 10);
            if (m instanceof Specimen) m.spawnAtLocation(p.level(),Sector.item("sample"));
            if (of(p).getIntOr("charge",0)>0 && p.getMainHandItem().is(Sector.item("scp_287"))) {
                m.spawnAtLocation(p.level(),Sector.item("soul"));
            }
        }

    }
}

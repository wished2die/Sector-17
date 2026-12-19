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
                say(p,"§bСектор 17 §7/ §fНажмите K для выбора происхождения. ПКМ со справочником — инструкция.");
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
        if (key==1) { n.putInt("hold",6); return; }
        if (key==2) { clearScan(n); return; }
        if (key==3 && n.getBooleanOr("near",false) && n.getIntOr("blink",0)==0) blink(p,n);
        if (key==4 || key==5) move(p,n,key==5);
        if (key==6 && n.getBooleanOr("pulse",false) && n.getIntOr("pulseCD",0)==0 && n.getIntOr("energy",0)>=25) {
            add(n,"energy",-25);
            n.putInt("pulseCD",120);
            for (Monster m : p.level().getEntitiesOfClass(Monster.class,p.getBoundingBox().inflate(9))) {
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING,140));
                if (p.hasLineOfSight(m)) {
                    m.knockback(1.3,p.getX()-m.getX(),p.getZ()-m.getZ());
                    m.hurtServer(p.level(),p.damageSources().playerAttack(p),stat(n,2));
                }
            }
            p.level().sendParticles(net.minecraft.core.particles.ParticleTypes.SONIC_BOOM,p.getX(),p.getY()+1,p.getZ(),1,0,0,0,0);
            p.level().playSound(null,p.blockPosition(),SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS,.6f,1.7f);
        }
        if (key>=11 && key<=13 && n.getIntOr("origin",0)==0) {
            n.putInt("origin",key-10);
            updateStats(p,n);
            say(p,ORIGIN[key-10] + " · происхождение закреплено");
        }
        if (key>=20 && key<=26) unlock(p,key-20);
        if (key==30) Expeditions.locate(p);
        if (key>=40 && key<=46) Research.craft(p,key-40);
        if (key>=50 && key<=53) Anomalies.drink(p,key-50);
        if (key==31) Gear.dress(p);
        if (key==32) Expeditions.escape(p);
        Link.send(p,0);
    }
    static void move(ServerPlayer p, CompoundTag n, boolean roll) {
        if (!n.getBooleanOr(roll?"roll":"dash",false)) {tip(p,"Навык закрыт · K"); return;}
        int cost = roll ? 20 : 28;
        if (n.getIntOr("moveCD",0)>0 || n.getIntOr("stamina",0)<cost || !p.onGround() || p.isPassenger()) return;
        var v = Vec3.directionFromRotation(0,p.getYRot()).scale(roll?.86:1.55);
        p.setDeltaMovement(v.x,.18,v.z);
        p.hurtMarked = true;
        spendStamina(n,cost);
        n.putInt("moveCD",roll?24:32);
        if (roll) n.putInt("evade",10);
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
        if (!n.contains("source") || pos.asLong()!=n.getLongOr("source",0L)) {
            n.putLong("source",pos.asLong());
            n.putInt("scan",0);
            n.putBoolean("lock",false);
        }
        if (n.getBooleanOr("lock",false)) return;
        int goal = b.camera ? 60 : Math.clamp(105-stat(n,2)*5-(n.getIntOr("timefield",0)>0?25:0),60,100);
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
        if (p.tickCount%5==0 || n.getIntOr("scan",0)>0 && p.tickCount%2==0 || n.getIntOr("blink",0)==1) Link.send(p,0);
    }
    @SubscribeEvent
    public void heal(LivingHealEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && of(p).getBooleanOr("heart",false)) e.setCanceled(true);
    }
    @SubscribeEvent
    public void incoming(LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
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
    public void wounds(LivingDamageEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getNewDamage()>=4) {
            int idx = e.getSource().is(DamageTypeTags.IS_FALL) ? 3 : p.getRandom().nextInt(4);
            var n = of(p);
            n.putInt(BODIES[idx],Math.min(3,n.getIntOr(BODIES[idx],0)+1));
            tip(p,"§cТравма · " + WOUNDS[idx] + "  §7/  Нужен бинт");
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
        if (e.getEntity() instanceof ServerPlayer p) {
            for (var echo : p.level().getEntitiesOfClass(Specimen.class,p.getBoundingBox().inflate(12),
                    s -> s.kind.equals("echo"))) {
                echo.setHealth(echo.getMaxHealth());
            }
        }
    }
}

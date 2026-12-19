package dev.sector17;

import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.*;

final class Profile {
    static final String[] ORIGIN = {"Не выбран", "Медик", "Разведчик", "Аналитик"};
    static final String[] STATS = {"str","agi","int"};
    static final String[] TALENTS = {"Сила","Ловкость","Интеллект","Перекат","Рывок","Импульс","Парирование"};
    static final String[] BODIES = {"head","body","arms","legs"};
    static final String[] WOUNDS = {"Голова","Грудь","Руки","Ноги"};
    static final String[] FLAGS = {"str","agi","int","roll","dash","pulse","parry"};
    static final String[] TIMERS = {"boost", "evade","staminaCD","sprintCD","moveCD","pulseCD","blink","readCD","machine","mute","charge","link","hidden","slow","timefield"};

    static CompoundTag of(Player p) {
        var root = p.getPersistentData();
        if (!root.contains(Sector.ID)) {
            var n = new CompoundTag();
            n.putInt("points", 3);
            n.putInt("stamina", 100);
            n.putInt("energy", 60);
            root.put(Sector.ID, n);
        }
        return root.getCompoundOrEmpty(Sector.ID);
    }
    static void say(Player p, String s) { p.displayClientMessage(Component.literal("§3[17] §f" + s), false); }
    static void tip(Player p, String s) { p.displayClientMessage(Component.literal(s), true); }
    static int add(CompoundTag n, String key, int delta) {
        int value = n.getIntOr(key,0) + delta;
        n.putInt(key, value);
        return value;
    }
    static int stat(CompoundTag n, int i) {
        int o = n.getIntOr("origin",0);
        int bonus = o == i + 1 ? 2 : (o > 0 && o % 3 == i ? -1 : 0);
        return (2 + bonus + n.getIntOr(STATS[i],0)) * (i < 2 && n.getIntOr("boost",0) > 0 ? 2 : 1);
    }
    static int stamina(CompoundTag n) { return (90 + stat(n,1)*5) / (n.getBooleanOr("heart",false) ? 3 : 1); }
    static int energy(CompoundTag n) { return (30 + stat(n,2)*15) / (n.getBooleanOr("heart",false) ? 2 : 1); }

    static void earn(ServerPlayer p, int xp) {
        var n = of(p);
        int total = n.getIntOr("xp",0)+xp;
        n.putInt("xp",total%100);
        if (total>=100) {
            add(n,"points",total/100);
            say(p, "§bОчки талантов: +"+(total/100)+" §7· Откройте K");
        }
    }
    static boolean learn(ServerPlayer p, String flag, int value) {
        var n = of(p);
        if (n.getBooleanOr(flag,false)) return false;
        n.putBoolean(flag,true);
        earn(p,value);
        return true;
    }
    static String requirement(CompoundTag n, int i) {
        if (n.getIntOr("origin",0)==0) return "Сначала выберите происхождение";
        if (i<3 && n.getIntOr(FLAGS[i],0)>=5 || i>=3 && n.getBooleanOr(FLAGS[i],false)) return "Изучено";
        if (i>=3) {
            int branch = i == 6 ? 1 : i-3;
            int rank = i == 6 ? 3 : 1;
            if (n.getIntOr(STATS[branch],0) < rank) return TALENTS[branch] + " · ранг " + rank;
            if (i==6 && !n.getBooleanOr("dash",false)) return "Нужен рывок";
            if (!n.getBooleanOr("tech"+branch,false)) return "Терминал · " + Sector.NAMES[branch];
        }
        return n.getIntOr("points",0)>0 ? "" : "Нет очков";
    }
    static void unlock(ServerPlayer p, int i) {
        var n = of(p);
        String msg = requirement(n,i);
        if (!msg.isEmpty()) { tip(p,msg); return; }
        add(n,"points",-1);
        if (i<3) add(n,FLAGS[i],1); else n.putBoolean(FLAGS[i],true);
        updateStats(p,n);
        say(p, "Изучено · " + TALENTS[i]);
    }
    static void modifier(Player p, Holder<Attribute> key, String name, double value) {
        var a = p.getAttribute(key);
        if (a == null) return;
        var id = Sector.id(name);
        var old = a.getModifier(id);
        if (old != null && old.amount() == value) return;
        a.removeModifier(id);
        if (value != 0) a.addTransientModifier(new AttributeModifier(id, value, AttributeModifier.Operation.ADD_VALUE));
    }
    static void updateStats(ServerPlayer p, CompoundTag n) {
        modifier(p,Attributes.MAX_HEALTH,"vitality",(stat(n,0)-2)*2 + n.getIntOr("implant",0));
        modifier(p,Attributes.MOVEMENT_SPEED,"agility",(stat(n,1)-2)*.004 - (n.getIntOr("legs",0)>0?.023:0));
        modifier(p,Attributes.ATTACK_DAMAGE,"might",n.getIntOr("arms",0)>0 ? -1 : 0);
        if (p.getHealth()>p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }
    static void boost(ServerPlayer p, long now) {
        var n = of(p);
        long[] prev = Arrays.stream(n.getLongArray("doses").orElseGet(() -> new long[0])).filter(t -> t > now-7200000L).toArray();
        long[] next = Arrays.copyOf(prev,prev.length+1);
        next[prev.length] = now;
        n.putLongArray("doses", Arrays.copyOfRange(next,Math.max(0,next.length-3),next.length));
        n.putInt("boost",2400);
        if (next.length >= 3) heart(p);
        updateStats(p,n);
    }
    static void heart(ServerPlayer p) {
        var n = of(p);
        if (!n.getBooleanOr("heart",false)) {
            n.putBoolean("heart",true);
            n.putInt("failure",0);
            say(p,"§cСердечная недостаточность. Нужна сыворотка!");
        }
    }
    static void spendStamina(CompoundTag n, int cost) {
        int remaining = Math.max(0, Math.min(n.getIntOr("stamina",0),stamina(n))-cost);
        n.putInt("stamina",remaining);
        if (remaining==0) {
            n.putInt("sprintCD",80);
            n.putInt("staminaCD",30);
        }
    }

    static void tick(ServerPlayer p, CompoundTag n) {
        int t = p.tickCount;
        for (String timer : TIMERS) if (n.getIntOr(timer,0)>0) add(n,timer,-1);
        if (n.getBooleanOr("heart",false)) {
            int elapsed = add(n,"failure",1);
            if (elapsed>=2400 && elapsed%20==0 && !p.isCreative()) {
                // Scripted 0.2 HP loss ignores armour, effects and absorption.
                if (p.getHealth()<=.201f) p.hurtServer(p.level(),p.damageSources().genericKill(),Float.MAX_VALUE);
                else p.setHealth(p.getHealth()-.2f);
            }
        }
        boolean sprint = p.isSprinting() && !p.isCreative() && n.getIntOr("sprintCD",0)==0;
        int current = Math.min(n.getIntOr("stamina",0),stamina(n));
        if (current!=n.getIntOr("stamina",0)) n.putInt("stamina",current);
        if (sprint && t%5==0 && current>0) {
            spendStamina(n,3);
        } else if (!sprint && current<stamina(n) && n.getIntOr("staminaCD",0)==0
                && n.getIntOr("moveCD",0)<=12) {
            int regen = n.getIntOr("body",0)>0 ? 1 : 1 + stat(n,1)/2;
            current = Math.min(current+regen,stamina(n));
            n.putInt("stamina",current);
            n.putInt("staminaCD",10);
        }
        if (t%5==0) {
            int gain = t%20==0 ? (n.getIntOr("head",0)>0?1:2+stat(n,2)/2) : 0;
            n.putInt("energy",Math.min(energy(n),n.getIntOr("energy",0)+gain));
        }
        if (n.getIntOr("sprintCD",0)>0 && !p.isCreative()) p.setSprinting(false);
        if (t%20==0) {
            updateStats(p,n);
            if (n.getBooleanOr("plague",false)) {
                p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,50));
                if (t%100==0) p.addEffect(new MobEffectInstance(MobEffects.POISON,50));
            } else if (p.getHealth()<p.getMaxHealth()
                && p.level().getGameRules().get(net.minecraft.world.level.gamerules.GameRules.NATURAL_HEALTH_REGENERATION)) {
                float bonus = t%100==0 && p.getFoodData().getFoodLevel()>=14 ? .15f*stat(n,0) : 0;
                p.heal(.05f+bonus);
            }
        }
    }
}

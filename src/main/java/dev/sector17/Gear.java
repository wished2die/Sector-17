package dev.sector17;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import static dev.sector17.Profile.*;

final class Gear extends Item {
    final String key;
    Gear(String key, Properties props) { super(props); this.key=key; }

    static boolean dress(ServerPlayer p) {
        var n = of(p);
        int worst = 0;
        for (int i=1;i<4;i++) if (n.getIntOr(BODIES[i],0)>n.getIntOr(BODIES[worst],0)) worst=i;
        if (n.getIntOr(BODIES[worst],0)==0 && p.getHealth()>=p.getMaxHealth()) {tip(p,"Ран нет"); return false;}
        if (!Research.pay(p,Sector.item("bandage"),1)) {tip(p,"Нужен бинт"); return false;}
        if (n.getIntOr(BODIES[worst],0)>0) {
            add(n,BODIES[worst],-1);
            tip(p,"Перевязка · "+WOUNDS[worst]);
        }
        p.heal(n.getIntOr("origin",0)==1?5:3);
        return true;
    }
    public InteractionResult use(Level l,Player player,InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer p)) return InteractionResult.SUCCESS;
        var n = of(p);
        int need = switch (key) {case "medkit","serum" -> 0; case "adrenaline","scp_268" -> 1;
            case "scp_287","soul","lit_energy" -> 2; default -> -1;};
        if (need>=0 && !n.getBooleanOr("tech"+need,false) && !p.isCreative()) {
            tip(p,"Нужен допуск · "+Sector.NAMES[need]);
            return InteractionResult.FAIL;
        }
        boolean consume = !key.startsWith("scp_");
        switch (key) {
            case "guide" -> { Link.send(p,2); consume=false; }
            case "lab_map" -> {Link.send(p,4); consume=false;}
            case "bandage" -> {dress(p);consume=false;}
            case "medkit" -> {
                if (n.getBooleanOr("heart",false)) {tip(p,"Сначала нужна сыворотка");return InteractionResult.FAIL;}
                for (String part : BODIES) n.remove(part);
                p.heal(12);
            }
            case "serum" -> {
                n.remove("heart"); n.remove("plague"); n.remove("failure");
                p.removeEffect(MobEffects.POISON); p.removeEffect(MobEffects.WEAKNESS);
                tip(p,"§bПоказатели стабильны");
            }
            case "adrenaline" -> boost(p,System.currentTimeMillis());
            case "lit_energy" -> {heart(p);n.putBoolean("plague",true);}
            case "soul" -> {n.putInt("energy",energy(n));p.heal(4);}
            case "scp_268" -> {
                n.putInt("hidden",400);
                p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,400,0,false,false));
                for (Mob m:l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(24)))
                    if (m.getTarget()==p) m.setTarget(null);
            }
            case "scp_287" -> {
                if(!Research.pay(p,Items.REDSTONE,1)) {tip(p,"Нужен редстоун"); return InteractionResult.FAIL;}
                n.putInt("charge",600);
                tip(p,"§bКлинок заряжен · 30 с");
            }
            case "scp_288" -> {
                for (var other:l.getEntitiesOfClass(ServerPlayer.class,p.getBoundingBox().inflate(12),
                    q -> q!=p && q.getInventory().countItem(this)>0)) {
                    other.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,400));
                    p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE,400));
                    other.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE,400));
                    p.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE,400));
                    tip(p,"Кольца связаны · защита в обмен на скорость работы");
                    return InteractionResult.SUCCESS;
                }
                tip(p,"Рядом нужен второй носитель кольца");
            }
            default -> {return InteractionResult.PASS;}
        }
        if (consume && !p.isCreative()) stack.shrink(1);
        if (!key.equals("guide") && !key.equals("lab_map")) p.getCooldowns().addCooldown(new ItemStack(this),key.equals("scp_268")?800:20);
        Link.send(p,0);
        return InteractionResult.SUCCESS;
    }
    public InteractionResult useOn(UseOnContext ctx) {
        if (!key.equals("scp_170")) return super.useOn(ctx);
        BlockPos at = ctx.getClickedPos().relative(ctx.getClickedFace());
        if (ctx.getPlayer() instanceof ServerPlayer p && p.level().mayInteract(p,at)) {
            for (LivingEntity v:p.level().getEntitiesOfClass(LivingEntity.class,new net.minecraft.world.phys.AABB(at).inflate(2), e -> e!=p))
                v.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,120,7));
            p.getCooldowns().addCooldown(new ItemStack(this),200);
        }
        return InteractionResult.SUCCESS;
    }
    public float getDestroySpeed(ItemStack s, BlockState b) {
        return key.equals("scp_117")?10:key.equals("scp_063")?65:super.getDestroySpeed(s,b);
    }
    public boolean isCorrectToolForDrops(ItemStack s,BlockState b) {
        return key.equals("scp_117") || super.isCorrectToolForDrops(s,b);
    }
    public boolean mineBlock(ItemStack s,Level level,BlockState b,BlockPos pos,LivingEntity user) {
        if (key.equals("scp_117") && user instanceof ServerPlayer p && !p.isCreative() && p.getRandom().nextFloat()<.2f)
            p.hurtServer(p.level(),p.damageSources().magic(),1);
        return true;
    }
}

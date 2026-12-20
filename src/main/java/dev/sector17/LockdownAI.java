package dev.sector17;

import java.util.Set;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.block.Blocks;

final class LockdownAI {
    private static final Set<String> NEUTRAL=Set.of("ld_eye_pod","ld_plant_cow","ld_electric_sheep","ld_elc_sheep_lamb",
        "ld_builder_bear","ld_scp_2295","ld_scp_josie","ld_mouse","ld_rat","ld_crystal_butterfly","ld_pterodactyl",
        "ld_young_girl","ld_dpersonnel","ld_heavy_golem","ld_omnivorous_rabbit","ld_blob_worm","ld_glow_drake",
        "ld_goo_wyvern","ld_gunk_wyvern","ld_ooze_drake","ld_slimy_belly","ld_eyeball");
    static boolean passive(String id){return id!=null&&NEUTRAL.contains(id);}
    static SoundEvent ambient(Specimen m){
        if(m.kind==null)return null;
        String sound=switch(m.kind){
            case "ld_plague_zombie" -> "patient_breath";
            case "echo" -> m.isResting096()?"shyguy_crying":null;
            case "ld_scp682" -> m.getTarget()==null?"682_idle":"682_aggro";
            case "ld_with_many_voices" -> m.getTarget()==null?"whisper_light":"many_voices_aggro";
            case "ld_scp_3199" -> "refuted_idle";
            case "ld_pterodactyl" -> "pterry_idle";
            case "ld_scp966" -> "sleep_killer_screech";
            case "ld_pink_flamingo" -> "scp1507idle";
            case "ld_eye_pod" -> "eyepod_move";
            case "ld_scp143_fr" -> "scp143idle";
            case "ld_scp4307" -> "scp4307idle";
            case "ld_bananazilla" -> "scp2761idle";
            case "ld_blob_worm","ld_glow_drake","ld_goo_wyvern","ld_gunk_wyvern","ld_ooze_drake","ld_slimy_belly" -> "dragon_snail_idle";
            default -> null;
        };
        return sound==null?null:Lockdown.sound(sound);
    }
    static boolean canSee(Specimen m,net.minecraft.world.entity.player.Player p){
        var head=p.getItemBySlot(EquipmentSlot.HEAD);
        return p.isSpectator()||(m.kind.equals("ld_scp966")?
            head.is(Lockdown.get("nightvision_goggles"))&&head.getDamageValue()<head.getMaxDamage()-1:
            head.is(Lockdown.get("3d_specs")));
    }
    static boolean mentions2521(String text){
        int i=0;
        for(char symbol:text.toCharArray())if(symbol=="2521".charAt(i)&&++i==4)return true;
        var words=java.util.List.of("two","five","two","one");
        i=0;
        for(var phrase:text.toLowerCase(java.util.Locale.ROOT).split(" ")){
            while(phrase.contains(words.get(i)))if(++i==4)return true;
        }
        return false;
    }
    static void tick(Specimen m){
        if(m.kind.equals("ld_scp2521")){
            if(!(m.getTarget() instanceof ServerPlayer target)||!target.isAlive()||target.isCreative()
                ||target.isSpectator()||target.level()!=m.level()||target.hasDisconnected()){m.discard();return;}
            m.getLookControl().setLookAt(target,10,10);
            m.getNavigation().stop();
            if(m.tickCount>=300){
                m.discard();
                target.teleportTo(target.getX(),target.level().getMinY()-2,target.getZ());
            }
            return;
        }
        if(m.tickCount%10!=0)return;
        var l=(ServerLevel)m.level();
        var p=l.getNearestPlayer(m,10);
        switch(m.kind){
            case "ld_scp682" -> {if(m.getHealth()<m.getMaxHealth())m.heal(4);}
            case "ld_omnivorous_rabbit" -> {
                if(p!=null&&p.isHolding(net.minecraft.world.item.Items.CARROT))m.getNavigation().moveTo(p,1);
                if(!l.getGameRules().get(net.minecraft.world.level.gamerules.GameRules.MOB_GRIEFING))return;
                if((m.rabbitCooldown-=10)>0)return;
                m.rabbitCooldown=100;
                if(l.random.nextInt(10)!=0)return;
                var pos=net.minecraft.core.BlockPos.containing(m.getX()+l.random.nextDouble(),m.getY()+l.random.nextDouble()*2,m.getZ()+l.random.nextDouble());
                var state=l.getBlockState(pos);
                if(state.isAir()||state.getDestroySpeed(l,pos)<0||l.getBlockEntity(pos)!=null)return;
                var hit=l.clip(new net.minecraft.world.level.ClipContext(m.blockPosition().atY(pos.getY()).getCenter(),pos.getCenter(),
                    net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,m));
                if(hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK&&hit.getBlockPos().equals(pos))l.removeBlock(pos,false);
            }
            case "ld_scp966","ld_spec_ghost","ld_deviant" -> {
                m.setInvisible(true);
                if(p!=null&&!canSee(m,p)&&m.distanceToSqr(p)<25)p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,40));
            }
            case "ld_scp_2295" -> {
                m.setShiftKeyDown(p!=null&&p.getHealth()<p.getMaxHealth()&&m.distanceToSqr(p)<4);
                if(p!=null&&p.getHealth()<p.getMaxHealth()){
                    m.getNavigation().moveTo(p,1.1);
                    if(m.distanceToSqr(p)<4&&m.tickCount%80==0){p.heal(2);if(p instanceof ServerPlayer sp)Integration.dress(sp);}
                }
            }
            case "ld_eye_pod","ld_scp_josie" -> {if(p!=null&&m.distanceToSqr(p)>6)m.getNavigation().moveTo(p,1);}
            case "ld_vermin_god","ld_scp_3199","ld_builder_bear" -> {
                if(p!=null&&m.tickCount%400==0)LockdownBlock.spawn(l,m.blockPosition().east(2),
                    m.kind.equals("ld_vermin_god")?"rat":m.kind.equals("ld_builder_bear")?"builder_bear_a":"scp3199hatchling");
            }
            case "ld_scp3199hatchling" -> {
                if(m.tickCount>2400&&Specimen.spawn(l,m.blockPosition(),"ld_scp_3199",true)!=null)m.discard();
            }
            case "ld_scp160","ld_pterodactyl","ld_crystal_butterfly","ld_scp_354_1" -> {
                if(!l.isEmptyBlock(m.blockPosition().below(2))&&l.isEmptyBlock(m.blockPosition().above(2)))m.setDeltaMovement(m.getDeltaMovement().add(0,.43,0));
            }
            case "ld_old_man","ld_old_man_d" -> {
                if(m.getTarget() instanceof ServerPlayer q&&m.horizontalCollision&&m.tickCount%60==0){
                    var at=Expeditions.landing(l,q.blockPosition().relative(q.getDirection().getOpposite(),3));
                    if(at!=null)m.teleportTo(at.getX()+.5,at.getY(),at.getZ()+.5);
                }
            }
            case "ld_scp_354_15","ld_scp143_fr" -> m.clearFire();
            case "ld_absent_shark","ld_scp4307","ld_swamp_woman" -> m.setAirSupply(m.getMaxAirSupply());
            case "ld_young_girl" -> {
                if(p!=null&&m.distanceToSqr(p)<9&&!p.isCreative())p.addEffect(new MobEffectInstance(MobEffects.NAUSEA,90));
            }
            case "ld_eyeball" -> {if(p!=null&&m.observedBy(p))p.addEffect(new MobEffectInstance(MobEffects.GLOWING,80));}
        }
    }
}

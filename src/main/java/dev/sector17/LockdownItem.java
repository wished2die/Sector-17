package dev.sector17;

import java.util.*;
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
import net.minecraft.world.phys.AABB;
import static dev.sector17.Lockdown.*;
import static dev.sector17.LockdownBlock.*;
import static dev.sector17.Profile.*;

final class LockdownItem extends Item {
    static final List<net.minecraft.resources.ResourceKey<Level>> DESTINATIONS=List.of(Level.OVERWORLD,LockdownRooms.POCKET,Expeditions.SHOP,Expeditions.MAZE);
    static void travel(ServerPlayer p,int index){
        if(!p.isHolding(get("teleport_tester"))||index<0||index>=DESTINATIONS.size())return;
        var dest=DESTINATIONS.get(index);
        if(dest==p.level().dimension())return;
        if(dest==Level.OVERWORLD){Expeditions.back(p);return;}
        var l=p.level().getServer().getLevel(dest);if(l==null)return;
        if(dest==LockdownRooms.POCKET)LockdownRooms.pocketTile(l,0,0);
        else Expeditions.tile(l,0,0,dest==Expeditions.SHOP);
        var pos=Expeditions.landing(l,new BlockPos(8,0,8));if(pos==null)return;
        if(p.level().dimension()==Level.OVERWORLD)of(p).putLong("home",p.blockPosition().asLong());
        if(p.teleportTo(l,pos.getX()+.5,pos.getY(),pos.getZ()+.5,Set.of(),180,0,true))of(p).putBoolean("travel",true);
    }
    final String key;
    LockdownItem(String k,Properties p){super(p);key=k;}
    static void readFile(ServerPlayer p,String number){
        learn(p,"ld_"+number,15);
        of(p).putString("ldPage",number);Link.send(p,96);
    }
    static void archive(ServerPlayer p){of(p).remove("ldPage");Link.send(p,96);}
    @Override public InteractionResult useOn(UseOnContext c){
        if(!key.startsWith("document_"))return super.useOn(c);
        String number=c.getItemInHand().getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getStringOr("Number","");
        if(!DATA.tokens().containsValue(number))return InteractionResult.PASS;
        if(c.getPlayer() instanceof ServerPlayer p&&!p.isSpectator()){
            var pos=c.getClickedPos();
            boolean marker=p.level().getBlockState(pos).is(tile("green_preview"));
            var at=marker?pos:pos.above();
            boolean preview=c.isSecondaryUseActive();
            if(!LockdownRooms.build(p,at,number,true,preview))return InteractionResult.FAIL;
            if(!preview){
                if(marker)p.level().removeBlock(pos,false);
                c.getItemInHand().consume(1,p);
            }
        }
        return InteractionResult.SUCCESS;
    }
    @Override public InteractionResult use(Level level,Player player,InteractionHand hand){
        if(!(player instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        String token=DATA.tokens().get(key);
        if(token!=null){readFile(p,token);return InteractionResult.SUCCESS;}
        var n=of(p);
        var l=p.level();
        var pos=p.blockPosition();
        boolean consume=false;
        switch(key){
            case "info_tablet" -> {if(p.isShiftKeyDown())Link.send(p,95);else archive(p);}
            case "deathdocument","label" -> archive(p);
            case "recipe_viewer" -> Link.send(p,94);
            case "document_euclid","document_keter","document_safe","document_thaumiel" -> {
                var tag=p.getItemInHand(hand).getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY);
                String number=tag.copyTag().getStringOr("Number","");
                if(DATA.tokens().containsValue(number))readFile(p,number);else archive(p);
            }
            case "panacea_pills" -> {
                p.removeAllEffects();p.heal(p.getMaxHealth());n.remove("heart");n.remove("failure");n.remove("plague");
                Integration.kit(p);consume=true;
            }
            case "flashlight" -> {
                var lamp=p.getItemInHand(hand);
                boolean on=!lit(lamp);
                if(on&&lamp.getDamageValue()>=lamp.getMaxDamage()-1){tip(p,"Разряжено");return InteractionResult.FAIL;}
                setLit(lamp,on);play(l,pos,on?"flashlight_on":"flashlight_off");
            }
            case "disease_encyclopedia" -> {
                var effects=List.of(MobEffects.POISON,MobEffects.WEAKNESS,MobEffects.SLOWNESS,MobEffects.BLINDNESS,MobEffects.HUNGER);
                effect(p,effects.get(l.random.nextInt(effects.size())),300);learn(p,"ld_1025",10);
            }
            case "water_canteen" -> {p.clearFire();p.getFoodData().eat(1,.15f);p.removeEffect(MobEffects.HUNGER);}
            case "pied_pipe" -> {
                play(l,pos,"pied_pipe_play");
                for(var m:l.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(15)))m.getNavigation().moveTo(p,1.1);
            }
            case "cowbell" -> {play(l,pos,"cowbell_ring");spawn(l,pos.offset(3,0,3),"cowbell_entity");}
            case "deadly_painting" -> {effect(p,MobEffects.DARKNESS,140);effect(p,MobEffects.WITHER,100);}
            case "vengefulapple","scp020vial","syringe" -> {n.putBoolean("plague",true);effect(p,MobEffects.POISON,160);consume=true;}
            case "syringe_empty" -> {play(l,pos,"syringe");p.hurtServer(l,p.damageSources().magic(),1);give(p,"syringe");consume=true;}
            case "teleport_tester" -> {n.putInt("ldUI",98);Link.send(p,98);}
            case "blue_key" -> Expeditions.shift(p,16);
            case "skeleton_key" -> open(l,pos,3,5);
            case "dragonegg","blobworm","glowdrake","goowyvern","gunkwyvern","oozedrake","slimybelly" -> {
                var kinds=List.of("blob_worm","glow_drake","goo_wyvern","gunk_wyvern","ooze_drake","slimy_belly");
                var kind=kinds.stream().filter(k->k.replace("_","").equals(key)).findFirst().orElseGet(()->kinds.get(l.random.nextInt(6)));
                spawn(l,pos.relative(p.getDirection(),2),kind);consume=true;
            }
            case "plant_cow_seeds" -> {spawn(l,pos.relative(p.getDirection(),2),"plant_cow");consume=true;}
            case "330a","330b","330c","330d","330e","330f","330g","pizza","cheese","thunder_meat","raw_thunder_meat" -> {
                p.getFoodData().eat(key.equals("pizza")?7:4,.55f);
                if(key.startsWith("330"))effect(p,List.of(MobEffects.SPEED,MobEffects.REGENERATION,MobEffects.JUMP_BOOST,
                    MobEffects.RESISTANCE,MobEffects.HASTE,MobEffects.NIGHT_VISION,MobEffects.ABSORPTION).get(key.charAt(3)-'a'),200);
                if(key.equals("raw_thunder_meat"))effect(p,MobEffects.HUNGER,120);
                if(key.equals("thunder_meat"))effect(p,MobEffects.STRENGTH,200);
                consume=true;
            }
            default -> {return InteractionResult.PASS;}
        }
        p.getCooldowns().addCooldown(new ItemStack(this),key.equals("cowbell")?240:20);
        if(consume)p.getItemInHand(hand).consume(1,p);
        return InteractionResult.SUCCESS;
    }
    static boolean lit(ItemStack lamp){
        return lamp.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
            net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getBooleanOr("On",false);
    }
    static void setLit(ItemStack lamp,boolean on){
        net.minecraft.world.item.component.CustomData.update(net.minecraft.core.component.DataComponents.CUSTOM_DATA,lamp,tag->tag.putBoolean("On",on));
    }
    static void light(ServerPlayer p){
        var level=p.level();
        var n=of(p);
        BlockPos at=null;
        for(var hand:InteractionHand.values()){
            var lamp=p.getItemInHand(hand);
            if(!lamp.is(get("flashlight"))||!lit(lamp))continue;
            var floor=level.getBlockState(p.blockPosition().below());
            if(lamp.getDamageValue()>=lamp.getMaxDamage()-1||floor.is(tile("stairs087"))||floor.is(tile("platform087"))){
                setLit(lamp,false);play(level,p.blockPosition(),"flashlight_off");continue;
            }
            if(!p.isCreative())lamp.setDamageValue(Math.min(lamp.getMaxDamage()-1,lamp.getDamageValue()+2));
            if(p.pick(10,1,true) instanceof net.minecraft.world.phys.BlockHitResult hit&&hit.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK)
                at=hit.getBlockPos().relative(hit.getDirection());
            break;
        }
        var beam=tile("light_block");
        if(n.contains("ldBeam")){
            var last=BlockPos.of(n.getLongOr("ldBeam",0));
            if(!last.equals(at)&&p.blockPosition().distSqr(last)<400&&level.getBlockState(last).is(beam))level.removeBlock(last,false);
            n.remove("ldBeam");
        }
        if(at!=null&&level.isInWorldBounds(at)&&level.mayInteract(p,at)&&(level.isEmptyBlock(at)||level.getBlockState(at).is(beam))){
            if(level.isEmptyBlock(at))level.setBlockAndUpdate(at,beam.defaultBlockState());
            level.scheduleTick(at,beam,40);n.putLong("ldBeam",at.asLong());
        }
    }
    static void tick(ServerPlayer p){
        var l=p.level();var n=of(p);
        if(l.dimension()==LockdownRooms.POCKET){
            if(l.getBlockState(p.blockPosition().below()).is(net.minecraft.world.level.block.Blocks.SEA_LANTERN)){Expeditions.back(p);return;}
            var c=p.chunkPosition();
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)LockdownRooms.pocketTile(l,c.x+x,c.z+z);
        }
        var goggles=p.getItemBySlot(EquipmentSlot.HEAD);
        var floor=l.getBlockState(p.blockPosition().below());
        if(floor.is(tile("platform087"))||floor.is(tile("stairs087"))||l.getBlockState(p.blockPosition()).is(tile("stairs087"))){
            if(goggles.is(get("nightvision_goggles")))p.removeEffect(MobEffects.NIGHT_VISION);
            if(!p.isCreative()&&floor.is(tile("platform087")))p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,300,0,false,false));
        }else if(goggles.is(get("nightvision_goggles"))&&goggles.getDamageValue()<goggles.getMaxDamage()-1){
            if(!p.isCreative())goggles.setDamageValue(Math.min(goggles.getMaxDamage()-1,goggles.getDamageValue()+10));
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,220,0,false,false));
        }
        if(p.getItemBySlot(EquipmentSlot.HEAD).is(get("3d_specs"))&&p.tickCount%200==0)
            spawn(l,p.blockPosition().offset(3,0,2),"deviant");
        if(p.tickCount%1200==0)n.remove("ldCandy");
    }
    @Override public float getDestroySpeed(ItemStack s,BlockState b){return key.equals("super_toothbrush")?65:super.getDestroySpeed(s,b);}
}

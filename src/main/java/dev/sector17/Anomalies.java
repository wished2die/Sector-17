package dev.sector17;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.AABB;
import static dev.sector17.Profile.*;
import static dev.sector17.Sector.*;
import static dev.sector17.FieldEvents.give;

final class Anomalies {
    static final String[] LIQUIDS = {"Вода","Молоко","Мёд","Свет"};
    static void delay(ServerPlayer p) {
        var n=of(p);
        n.putInt("machine",160);
        n.putInt("delay",20+p.getRandom().nextInt(60));
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,70));
        p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY,70));
        tip(p,"§5Потеря синхронизации");
    }
    static void drink(ServerPlayer p,int i) {
        var at=FieldEvents.target(p);
        if(at==null || of(p).getIntOr("machine",0)>0) return;
        var state=p.level().getBlockState(at);
        if(!state.is(block("scp_294")))return;
        if(!Research.pay(p,Items.IRON_NUGGET,2)){tip(p,"Нужны два железных самородка");return;}
        of(p).putInt("machine",30);
        switch (i) {
            case 0 -> {p.clearFire();p.getFoodData().eat(2,.2f);}
            case 1 -> p.removeAllEffects();
            case 2 -> { p.getFoodData().eat(6,.5f); p.removeEffect(MobEffects.POISON); }
            case 3 -> p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,1200));
        }
        tip(p,"§bSCP-294 · "+LIQUIDS[i]);
    }
    static void locker(ServerPlayer p) {
        var n=of(p);
        if (p.isShiftKeyDown()) n.putInt("dial",(n.getIntOr("dial",0)+1)%5);
        int dial=n.getIntOr("dial",0);
        String key="vault_"+dial;
        var vault=new SimpleContainer(27);
        var data=n.getCompoundOrEmpty(key);
        for(int i=0;i<27;i++) {
            var stack=data.read("s"+i,ItemStack.CODEC,p.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE));
            if(stack.isPresent()) vault.setItem(i,stack.get());
        }
        vault.addListener(container -> {
            var contents=new CompoundTag();
            for(int i=0;i<27;i++) if(!container.getItem(i).isEmpty())
                contents.store("s"+i,ItemStack.CODEC,p.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE),container.getItem(i));
            n.put(key,contents);
        });
        p.openMenu(new SimpleMenuProvider((id,inv,user)->ChestMenu.threeRows(id,inv,vault),
            Component.literal("216  /  "+String.format("%07d",dial*123791))));
    }
    static void use(ServerPlayer p,BlockPos at,String code) {
        var n=of(p);
        ServerLevel l=p.level();
        if (n.getIntOr("machine",0)>0) {tip(p,"Стабилизация…");return;}
        n.putInt("machine",20);
        if (learn(p,"seen"+code,25)) say(p,"Архив · SCP-"+code+"  +25 опыта");
        var area=new AABB(at).inflate(6);
        var hosts=l.getEntitiesOfClass(Monster.class,area,LivingEntity::isAlive);
        switch (code) {
            case "049","069","280" -> {
                String kind=code.equals("049")?"orderly":code.equals("069")?"echo":"shade";
                if (!l.getEntitiesOfClass(Specimen.class,area,s->s.kind.equals(kind)).isEmpty()) {
                    tip(p,"§cКамера уже открыта");break;
                }
                var pos=Expeditions.landing(l,at.above());
                if (pos!=null) Specimen.spawn(l,pos,kind,false);
                n.putInt("machine",200);
            }
            case "077" -> {
                var state=l.getBlockState(at);
                if (p.isShiftKeyDown()) LabBlock.vapor(l,at);
                else {
                    l.setBlockAndUpdate(at,state.setValue(LabBlock.ACTIVE,true));
                    l.scheduleTick(at,state.getBlock(),24000);
                    tip(p,"Руны прочитаны · изоляция на сутки");
                }
            }
            case "090" -> {
                int row=add(n,"row",1);
                tip(p,"Положение куба · "+row%23+" / 23");
                if(row%5==0) {
                    p.addEffect(new MobEffectInstance(MobEffects.DARKNESS,140));
                    var pos=Expeditions.landing(l,at.above());
                    if(pos!=null) Specimen.spawn(l,pos,"shade",false);
                }
            }
            case "094" -> tip(p,"§cГоризонт событий · контакт поглощает предметы");
            case "141" -> {
                if (hosts.isEmpty() || !Research.pay(p,Items.PAPER,1)) {tip(p,"Нужны лист и враждебная цель рядом");break;}
                var accused=hosts.getFirst();
                accused.addEffect(new MobEffectInstance(MobEffects.GLOWING,400));
                accused.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,400,2));
                for (var m:hosts) if(m!=accused) m.setTarget(accused);
                say(p,"Приговор переписан · "+accused.getName().getString());
            }
            case "155" -> {
                if(!Research.pay(p,Items.REDSTONE,1)){tip(p,"Для запуска нужен редстоун");break;}
                for (var v:l.getEntitiesOfClass(LivingEntity.class,new AABB(at).inflate(5))) {
                    v.addEffect(new MobEffectInstance(MobEffects.SPEED,300,2));
                    v.addEffect(new MobEffectInstance(MobEffects.HASTE,300,3));
                    if (v instanceof ServerPlayer other) of(other).putInt("timefield",300);
                }
            }
            case "158" -> {
                if(hosts.isEmpty() || !Research.pay(p,Items.GLASS_BOTTLE,1)){tip(p,"Нужны цель в 6 м и пузырёк");break;}
                var victim=hosts.getFirst();
                if (victim.getPersistentData().getBooleanOr("extracted",false)) {give(p,new ItemStack(Items.GLASS_BOTTLE)); break;}
                victim.getPersistentData().putBoolean("extracted",true);
                victim.setNoAi(true);
                give(p,new ItemStack(item("soul")));
            }
            case "159" -> {
                var state=l.getBlockState(at).cycle(LabBlock.ACTIVE);
                l.setBlockAndUpdate(at,state);
                if(state.getValue(LabBlock.ACTIVE))l.scheduleTick(at,state.getBlock(),2);
                tip(p,state.getValue(LabBlock.ACTIVE)?"CLOSED · периметр закрыт":"OPEN · периметр открыт");
            }
            case "167","3008" -> Expeditions.travel(p,code.equals("3008"));
            case "176" -> {
                l.sendParticles(ParticleTypes.SOUL,at.getX()+.5,at.getY(),at.getZ()+.5,30,1,1,1,.05);
                for (var v:l.getEntitiesOfClass(LivingEntity.class,area.inflate(12),v->v!=p))
                    v.addEffect(new MobEffectInstance(MobEffects.GLOWING,240));
                say(p,"Запись завода · в пустом цеху проступили силуэты.");
            }
            case "179" -> {
                var threats=l.getEntitiesOfClass(Monster.class,area.inflate(50));
                for (var v:threats) v.addEffect(new MobEffectInstance(MobEffects.GLOWING,260));
                tip(p,"Солнечный сигнал · угроз поблизости "+threats.size());
            }
            case "183" -> tip(p,"§eНатянутые нити · двигайтесь крадучись");
            case "195" -> {
                if (learn(p,"sealed",50))give(p,new ItemStack(item("sample")));
                say(p,"Герметичный образец · архив поиска и отслеживания. Вскрытие запрещено.");
                for (var v:hosts) v.addEffect(new MobEffectInstance(MobEffects.GLOWING,100));
            }
            case "212" -> {
                if(n.getIntOr("implant",0)>=4 || !Research.pay(p,item("sample"),2)) {tip(p,"Два образца · до двух операций");break;}
                add(n,"implant",2);
                Integration.injury(p,true);updateStats(p,n);
                say(p,"Модификация тела · +2 к максимуму здоровья, нужны перевязки");
            }
            case "216" -> locker(p);
            case "233" -> {
                int e=n.getIntOr("energy",0);
                n.putInt("energy",Math.min(energy(n),(e/23+1)*23));
                tip(p,"Основание 23 · энергия округлена");
            }
            case "243" -> {
                for(var ent:l.getEntitiesOfClass(ItemEntity.class,area)) {
                    if(ent.getItem().getCount()<5)continue;
                    var m=Specimen.spawn(l,ent.blockPosition(),"swarm",false);
                    if (m!=null) {ent.getItem().shrink(5);m.addEffect(new MobEffectInstance(MobEffects.LEVITATION,25));}
                    return;
                }
                tip(p,"Бросьте рядом стопку из пяти предметов");
            }
            case "259" -> shiftByFacing(p);
            case "261" -> {
                if (!Research.pay(p,Items.IRON_NUGGET,1)){tip(p,"Нужен железный самородок");break;}
                int cycle=(int)(l.getGameTime()/200%4);
                give(p,new ItemStack(new Item[]{Items.GLOW_BERRIES,Items.CHORUS_FRUIT,Items.COOKIE,Items.DRIED_KELP}[cycle],2));
            }
            case "294" -> { n.putInt("machine",0); Link.send(p,5); }
            case "301" -> delay(p);
            case "343" -> {
                if (learn(p,"mercy",75)) { n.remove("heart");n.remove("plague");p.heal(p.getMaxHealth()); }
                else giveBlessing(p);
                say(p,"Пустая комната · «Ты можешь выйти в любой момент».");
            }
        }
        Link.send(p,0);
    }
    static void giveBlessing(ServerPlayer p) {
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION,100));
    }
    static void shiftByFacing(ServerPlayer p) {
        Expeditions.shift(p,p.getDirection().getAxis().isHorizontal() && p.getDirection().getStepX()!=0?32:12);
    }
}

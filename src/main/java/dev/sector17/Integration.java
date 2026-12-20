package dev.sector17;

import ichttt.mods.firstaid.api.damagesystem.AbstractDamageablePart;
import ichttt.mods.firstaid.common.init.FirstAidDataAttachments;
import io.github.apace100.origins.origin.Origin;
import net.combat_roll.api.event.ServerSideRollEvents;
import net.minecraft.server.level.ServerPlayer;
import static dev.sector17.Profile.*;

final class Integration {
    static void register(){
        ServerSideRollEvents.PLAYER_START_ROLLING.register((p,dir)->{
            var n=of(p);
            if(n.getBooleanOr("roll",false)){
                n.putInt("evade",10);
                add(n,"stamina",Math.min(10,Math.max(0,stamina(n)-n.getIntOr("stamina",0))));
            }
        });
    }
    static AbstractDamageablePart[] parts(ServerPlayer p){
        var m=p.getData(FirstAidDataAttachments.DAMAGE_MODEL);
        return new AbstractDamageablePart[]{m.HEAD,m.BODY,m.LEFT_ARM,m.RIGHT_ARM,m.LEFT_LEG,m.RIGHT_LEG,m.LEFT_FOOT,m.RIGHT_FOOT};
    }
    static void sync(ServerPlayer p){
        var n=of(p);
        int selected=0;
        for(var origin:Origin.get(p).values()){
            var id=origin.getIdentifier();
            if(id!=null && id.getNamespace().equals(Sector.ID))
                selected=switch(id.getPath()){case "medic"->1;case "scout"->2;case "analyst"->3;default->0;};
        }
        n.putInt("origin",selected);
        var limbs=parts(p);
        int[] severity=new int[4];
        int fractures=0;
        for(int i=0;i<limbs.length;i++){
            var a=limbs[i];
            float fraction=a.currentHealth/Math.max(1,a.getMaxHealth());
            int group=i<2?i:i<4?2:3;
            severity[group]=Math.max(severity[group],fraction<=.25?3:fraction<=.55?2:fraction<1?1:0);
            if(i>=2 && fraction<=.25)fractures|=1<<i;
        }
        if((fractures & ~n.getIntOr("fractures",0))!=0)tip(p,"§cПерелом · используйте бинт или аптечку");
        n.putInt("fractures",fractures);
        for(int i=0;i<4;i++)n.putInt(BODIES[i],severity[i]);
    }
    static void injury(ServerPlayer p, boolean arm){
        var a=parts(p)[(arm?2:4)+p.getRandom().nextInt(2)];
        a.damage(Math.max(0,a.currentHealth-a.getMaxHealth()*.22f),p,true);
        refresh(p);
    }
    static void refresh(ServerPlayer p){
        p.getData(FirstAidDataAttachments.DAMAGE_MODEL).scheduleResync();
        sync(p);
        updateStats(p,of(p));
    }
    static boolean dress(ServerPlayer p){
        var n=of(p);
        AbstractDamageablePart worst=null;
        float min=1;
        for(var a:parts(p)){
            float ratio=a.currentHealth/Math.max(1,a.getMaxHealth());
            if(ratio<min){worst=a;min=ratio;}
        }
        if(worst==null || n.getBooleanOr("heart",false)){tip(p,worst==null?"Ран нет":"Сначала нужна сыворотка");return false;}
        if(!Research.pay(p,Sector.item("bandage"),1)){tip(p,"Нужен бинт");return false;}
        worst.heal((n.getIntOr("origin",0)==1?5:3)+Talents.level(n,"care"),p,true);
        refresh(p);
        tip(p,"§aПеревязка завершена");
        return true;
    }
    static void kit(ServerPlayer p){
        for(var a:parts(p))a.heal(a.getMaxHealth(),p,true);
        refresh(p);
    }
}

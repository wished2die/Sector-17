package dev.sector17;

import java.util.Map;
import net.minecraft.client.model.geom.*;
import net.minecraft.util.Mth;

final class SpecimenMotion {
    static void animate(String id,Map<String,ModelPart> p,LockdownModel.State s){
        float age=s.ageInTicks,step=s.walkAnimationPos*.68f,amount=Math.min(1,s.walkAnimationSpeed);
        if(id.equals("swarm")){
            for(int i=0;i<7;i++){
                var bug=p.get("beetle"+i);
                bug.x+=Mth.cos(age*.2f+i)*2;bug.y+=Mth.sin(age*.17f+i)*1.6f;bug.z+=Mth.sin(age*.2f+i)*2;
                bug.yRot+=age*.19f;
                for(int side:new int[]{-1,1})p.get("wing"+i+"_"+side).zRot=side*Mth.sin(age*2+i);
            }
            return;
        }
        var head=p.get("head");
        head.yRot+=Mth.clamp(s.yRot,-60,60)*Mth.DEG_TO_RAD;
        head.xRot+=s.xRot*Mth.DEG_TO_RAD;
        float swing=Mth.sin(Mth.PI*s.attack), gait=Mth.cos(step)*amount;
        switch(id){
            case "builder_bear_a","builder_bear_c" -> {
                boolean scrap=id.equals("builder_bear_c");
                var body=p.get("body");
                body.zRot+=gait*(scrap?.18f:.09f);
                body.xRot+=swing*.32f;
                head.zRot+=scrap?.15f*Mth.cos(age*.09f):.08f*Mth.sin(age*.23f);
                for(int side:new int[]{-1,1}){
                    p.get("leg"+side).xRot+=side*gait*.75f;
                    p.get("arm"+side).xRot-=side*gait*.7f+swing*1.35f+(scrap?.3f:0);
                    if(!scrap)p.get("ear"+side).zRot+=side*.14f*Mth.sin(age*.35f);
                }
                return;
            }
            case "shadow_spider" -> {
                p.get("sac").xRot+=.12f*Mth.sin(age*.18f);
                for(int side:new int[]{-1,1}){
                    p.get("fang"+side).zRot+=side*swing*.56f;
                    for(int i=0;i<4;i++){
                        String n=side+"_"+i;
                        float cycle=step*2+i*2.35f;
                        p.get("arm"+n).yRot+=Mth.cos(cycle)*amount*.44f;
                        float lift=Math.max(0,side*Mth.sin(cycle))*amount;
                        p.get("arm"+n).zRot-=side*lift*.38f;
                        p.get("tip"+n).zRot+=side*lift*.61f;
                    }
                }
                return;
            }
            case "scp059_blizzard" -> {
                for(int i=0;i<4;i++)p.get("tail"+i).yRot+=.27f*Mth.sin(age*.14f-i*.7f);
                for(int side:new int[]{-1,1}){
                    for(int i=0;i<2;i++)p.get("leg"+side+"_"+i).xRot+=side*gait*(i==0?.86f:-.86f);
                    p.get("ear"+side).xRot-=s.attacking?.81f:.08f*Mth.sin(age*.2f+side);
                }
                head.z-=swing*2.4f;
                return;
            }
            case "hostile_golem" -> {
                p.get("body").y+=Math.abs(gait)*.55f;
                p.get("body").yRot+=.08f*gait;
                p.get("arm1").xRot+=s.attacking?-.7f:-gait*.27f;
                p.get("arm-1").xRot+=s.attacking?-.25f:gait*.27f;
                p.get("barrel").z+=swing*3;
                for(int side:new int[]{-1,1})p.get("leg"+side).xRot+=side*gait*.54f;
                return;
            }
            case "scp3199hatchling" -> {
                p.get("neck").xRot+=.12f*Mth.sin(age*.29f)+swing*.55f;
                p.get("jaw").xRot+=.13f+.1f*Mth.sin(age*.38f)+swing*.66f;
                p.get("body").y-=Math.abs(gait)*1.6f;
                for(int side:new int[]{-1,1}){
                    p.get("leg"+side).xRot+=side*gait*.98f;
                    p.get("arm"+side).zRot-=side*(.21f*Mth.sin(age*.66f)+swing);
                }
                return;
            }
        }
        if(id.equals("omnivorous_rabbit")){
            float hop=Math.abs(Mth.sin(step))*amount;
            p.get("body").y-=hop*3;
            for(int side:new int[]{-1,1}){
                p.get("ear"+side).xRot+=.1f*Mth.sin(age*.16f+side)+hop*.4f;
                p.get("leg"+side).xRot+=hop*.7f;p.get("paw"+side).xRot-=hop*.6f;
            }
            return;
        }
        boolean staff=id.equals("employee"),old=id.startsWith("old_man");
        float pulse=Mth.sin(age*.14f),lurch=Mth.cos(step)*amount;
        float hit=Mth.sin(Mth.sqrt(s.attack)*Mth.PI);
        var torso=p.get("torso");
        if(s.rising){
            float remaining=1-Mth.clamp(age/34f,0,1);
            remaining*=remaining*(3-2*remaining);
            var base=p.get("");
            base.xRot-=remaining*1.52f;
            base.y+=24*(1-Mth.cos(base.xRot))-2*remaining;
            base.z-=12*Mth.sin(base.xRot);
            head.xRot+=remaining*.38f;
            p.get("armL").xRot-=remaining*.84f;
            p.get("armR").xRot-=remaining*1.21f;
        }
        torso.xRot+=.03f*pulse+(s.attacking?.18f:0)+.16f*hit;
        torso.zRot+=lurch*(staff?.04f:.115f);
        head.xRot-=torso.xRot*.6f;
        if(!staff){
            head.zRot+=.06f*pulse+.12f*Mth.sin(age*.76f)*Math.max(0,Mth.cos(age*.17f));
            p.get("jaw").xRot+=.12f+.1f*pulse+hit*.34f;
        }
        for(int side:new int[]{-1,1}){
            String k=side>0?"L":"R";
            float stride=lurch*side;
            p.get("thigh"+k).xRot+=stride*.72f;
            p.get("shin"+k).xRot+=Math.max(0,-stride)*.46f;
            var arm=p.get("arm"+k);
            arm.xRot-=stride*.42f+(staff?0:old?.46f:side>0?.76f:.25f);
            arm.xRot-=s.attacking?.66f:0;
            arm.xRot-=hit*(side>0?.56f:1.04f);
            arm.zRot-=side*(.04f*pulse+hit*.17f);
            p.get("forearm"+k).xRot-=.16f+(staff?.12f:side>0?.28f:.5f)+pulse*.07f;
            p.get("hand"+k).xRot+=.3f+Mth.sin(age*.24f+side)*.12f;
        }
    }
}

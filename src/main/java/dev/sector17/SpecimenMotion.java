package dev.sector17;

import java.util.Map;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

final class SpecimenMotion {
    static void details(String key,Map<String,PartDefinition> parts){
        // Extra silhouettes for variants that shared one mesh in 1.12.
        switch(key){
            case "builder_bear_a" -> {
                for(int s:new int[]{-1,1})parts.get("Block2").addOrReplaceChild("ear"+s,
                    CubeListBuilder.create().texOffs(14,14).addBox(-1,-2,-1,2,4,2),PartPose.offsetAndRotation(2*s,-9,1,0,0,s*.45f));
            }
            case "builder_bear_c" -> {
                for(int i=0;i<4;i++)parts.get("Block2").addOrReplaceChild("rod"+i,
                    CubeListBuilder.create().texOffs(14,14).addBox(0,-5,0,1,6,1),PartPose.offsetAndRotation(i-2,-9,2,.8f,0,(i-1.5f)*.3f));
            }
            case "shadow_spider" -> {
                for(int s:new int[]{-1,1})parts.get("Head").addOrReplaceChild("tusk"+s,
                    CubeListBuilder.create().texOffs(13,2).addBox(-.5f,-.5f,-2,1,3,1),PartPose.offsetAndRotation(s*1.6f,.2f,-2,.38f,0,s*.2f));
            }
            case "scp059_blizzard" -> {
                for(int i=0;i<5;i++)parts.get("body").addOrReplaceChild("crest"+i,
                    CubeListBuilder.create().texOffs(0,0).addBox(-.5f,-3,0,1,4,2),PartPose.offsetAndRotation(0,-2.5f,i*2,.4f,0,0));
            }
            case "hostile_golem" -> parts.get("Gun").addOrReplaceChild("shield",
                CubeListBuilder.create().texOffs(34,54).addBox(-1,-1,0,6,6,2),PartPose.offset(0,0,2));
            case "scp3199hatchling" -> parts.get("head").addOrReplaceChild("crown",
                CubeListBuilder.create().texOffs(9,3).addBox(-2,-2,-2,4,3,4),PartPose.offset(0,-5,0));
        }
    }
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

package dev.sector17;

import java.util.Map;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

/** Echo skin uses two texels per unit of the original Lockdown skeleton. */
final class EchoModel {
    static final boolean ENABLED=!Boolean.getBoolean("scpsurvival.legacy096");
    static boolean use(String key){return ENABLED&&key.equals("shy_guy");}
    static void bake(LockdownModel.Mesh spec,Map<String,PartDefinition> bones){
        for(var piece:spec.parts()){
            var p=piece.pivot();var r=piece.rot();var b=piece.box();
            var cube=CubeListBuilder.create();
            String key=piece.key();
            switch(key){
                case "upperbody" -> {
                    cube.texOffs(0,26).addBox(-8,-16,-4.5f,16,14,9);
                    cube.texOffs(18,50).addBox(-1,-14,4.35f,2,10,1);
                    for(int i=0;i<4;i++)for(int side:new int[]{-1,1})
                        cube.texOffs(0,50).addBox(side<0?-7:1,-12+i*2,-5.1f+i*.12f,6,1,2);
                }
                case "lowerbody" -> cube.texOffs(52,26).addBox(-5,-3,-6.5f,10,12,7)
                    .texOffs(0,64).addBox(-7,8,-7.5f,14,6,9);
                case "shape3" -> cube.texOffs(0,64).addBox(-7,0,-4.5f,14,2,9);
                case "shape4","shape5","shape1" -> {}
                case "neck" -> cube.texOffs(88,26).addBox(-3.5f,-6,-6.5f,7,8,7);
                case "head" -> cube.texOffs(0,0).addBox(-7,-10.5f,-9,14,11,13)
                    .texOffs(56,0).addBox(-6,-11.3f,-8,12,1,11);
                case "upperleftarm","upperrightarm" -> cube.texOffs(36,48).addBox(2*b[0]-.5f,-2,-3.5f,7,6,7)
                    .texOffs(0,98).addBox(2*b[0]+.5f,2,-2.5f,5,6,5);
                case "shape13","shape17" -> cube.texOffs(0,98).addBox(-2.5f,-.2f,-2.5f,5,17,5);
                case "lowerleftarm","lowerrightarm" -> {
                    cube.texOffs(22,98).addBox(-2,0,-4,4,17,4)
                        .texOffs(22,98).addBox(-2,17,-4,4,7,4);
                    if(key.equals("lowerleftarm"))cube.texOffs(86,98).addBox(-3,17,-5,6,4,6)
                        .texOffs(86,110).addBox(-2.5f,17.4f,-5.8f,5,3,1);
                }
                case "lefthand","righthand" -> cube.texOffs(40,98).addBox(-1.5f,-.5f,-3,3,5,6);
                case "upperleftleg","upperrightleg" -> cube.texOffs(48,64).addBox(-3,1,-3,6,17,6)
                    .texOffs(74,64).addBox(-3.5f,-1,-3.5f,7,10,7)
                    .texOffs(74,82).addBox(-2,9,-3.4f,4,2,1);
                case "lowerleftleg","lowerrightleg" -> cube.texOffs(104,64).addBox(-2.5f,0,.5f,5,17,5)
                    .texOffs(34,82).addBox(-2.5f,-1,-.8f,5,4,3);
                case "leftfoot","rightfoot" -> cube.texOffs(0,82).addBox(-3,-2,-6.8f,6,4,10);
                default -> cube.texOffs(b[4]==1?68:74,98).addBox(b[0]*2,b[1]*2,b[2]*2,b[3]*2,b[4]*2,b[5]*2,new CubeDeformation(-.09f));
            }
            var part=bones.get(piece.parent()).addOrReplaceChild(key,cube,
                PartPose.offsetAndRotation(2*p[0],2*p[1],2*p[2],r[0],r[1],r[2]));
            bones.put(key,part);
        }
        var head=bones.get("head");
        head.addOrReplaceChild("throat",CubeListBuilder.create().texOffs(96,0).addBox(-5,0,-8,10,7,5),PartPose.offset(0,.35f,0));
        head.addOrReplaceChild("jaw",CubeListBuilder.create().texOffs(56,13).addBox(-5,0,-8,10,3,9)
            .texOffs(96,14).addBox(-4,-.8f,-7.8f,8,1,1),PartPose.offset(0,.35f,0));
    }
    static void animate(Map<String,ModelPart> bones,LockdownModel.State s){
        var pose=bones.get("");pose.xScale=pose.yScale=pose.zScale=.5f;
        float age=s.ageInTicks;
        boolean crying=s.poseIndex==2;
        float breath=Mth.sin(age*(crying?.54f:.105f));
        var chest=bones.get("upperbody");var head=bones.get("head");
        chest.xRot+=breath*(crying?.032f:.009f);
        if(crying){head.z+=3.1f;head.zRot+=.042f*Mth.sin(age*1.52f);}
        float gape=s.hunting?6.6f+.35f*Mth.sin(age*.52f):crying?1.8f+.8f*breath:.08f+.07f*breath;
        head.getChild("jaw").y+=gape;
        head.getChild("throat").yScale=Math.max(.02f,gape/7);
    }
}

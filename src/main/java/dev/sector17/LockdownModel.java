package dev.sector17;

import java.util.*;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.*;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

final class LockdownModel extends EntityModel<LockdownModel.State> {
    record Piece(String key,int u,int v,float[] pivot,float[] rot,String parent,float[] box,boolean mirror){}
    record Mesh(int[] tex,List<Piece> parts){}
    record Motion(ModelPart part,int side,boolean head,boolean wing){}
    static final class State extends LivingEntityRenderState {
        int poseIndex;
        float attack;
        boolean rising,hunting,attacking,healing,grounded,swinging;
    }
    private final List<String> names;
    private final List<Map<String,ModelPart>> skeletons=new ArrayList<>();
    private final List<List<Motion>> motions=new ArrayList<>();
    private final List<ModelPart> poses=new ArrayList<>();
    private static ModelLayerLocation layer(String name){return new ModelLayerLocation(Sector.id("ld_"+name),"main");}
    static Lockdown.Creature definition(String id){
        var d=Lockdown.DATA.mobs().get(id);
        if(d==null)return new Lockdown.Creature(id,"custom/"+id,id.equals("employee")?.8f:.5f,1);
        if(!d.model().equals("-"))return d;
        return new Lockdown.Creature(d.key(),"custom/"+d.key(),d.width(),d.height());
    }
    private static Mesh mesh(String key){
        return Lockdown.read(key.startsWith("custom/")?key:"models/"+key,Mesh.class);
    }
    static void layers(EntityRenderersEvent.RegisterLayerDefinitions e){
        for(var id:Sector.mobs.keySet()){
            var d=definition(id);
            e.registerLayerDefinition(layer(d.key()),()->bake(d));
        }
    }
    private static List<String> variants(Lockdown.Creature d){
        return switch(d.key()){
            case "shy_guy" -> List.of(d.model(),"SCP096Sitting","SCP096Crying","SCP096Hunting");
            case "scp_josie" -> List.of(d.model(),"ModelJosieSitting");
            case "scp_3199" -> List.of(d.model(),"SCP3199Hunt");
            case "pterodactyl" -> List.of(d.model(),"SCP_346_flying");
            case "bananazilla" -> List.of(d.model(),"Bananazilla_Swimming");
            case "scp4307" -> List.of(d.model(),"SCP_4307_swimming");
            default -> List.of(d.model());
        };
    }
    private static LayerDefinition bake(Lockdown.Creature d){
        var mesh=new MeshDefinition();
        int w=64,h=32;
        for(var model:variants(d)){
            Mesh spec=mesh(model);
            w=spec.tex[0];h=spec.tex[1];
            var parts=new HashMap<String,PartDefinition>();
            parts.put("",mesh.getRoot().addOrReplaceChild(model,CubeListBuilder.create(),PartPose.ZERO));
            if(EchoModel.use(d.key())){
                EchoModel.bake(spec,parts);
                w=h=128;
                continue;
            }
            for(var p:spec.parts){
                var b=p.box;var a=p.rot;var o=p.pivot;
                var cube=CubeListBuilder.create().texOffs(p.u,p.v).mirror(p.mirror)
                    .addBox(b[0],b[1],b[2],b[3],b[4],b[5],new CubeDeformation(b[6]));
                parts.put(p.key,parts.get(p.parent).addOrReplaceChild(p.key,cube,PartPose.offsetAndRotation(o[0],o[1],o[2],a[0],a[1],a[2])));
            }
            SpecimenMotion.details(d.key(),parts);
        }
        return LayerDefinition.create(mesh,w,h);
    }
    private LockdownModel(ModelPart root,Lockdown.Creature def){
        super(root);
        names=variants(def);
        for(String name:variants(def)){
            var pose=root.getChild(name);
            poses.add(pose);
            var bones=new HashMap<String,ModelPart>();bones.put("",pose);
            var list=new ArrayList<Motion>();
            for(var p:mesh(name).parts){
                var part=bones.get(p.parent).getChild(p.key);bones.put(p.key,part);
                var k=p.key.toLowerCase(Locale.ROOT);
                boolean head=k.equals("head"),wing=k.contains("wing");
                if(k.matches(".*(lower|bottom|middle|child|tip|finger).*"))continue;
                int side=k.contains("left")||k.endsWith("1")||k.endsWith("3")?1:-1;
                if(k.contains("arm")||k.contains("shoulder"))side=-side;
                else if(!k.contains("leg")&&!wing&&!head)continue;
                list.add(new Motion(part,side,head,wing));
            }
            skeletons.add(bones);motions.add(list);
        }
    }
    @Override public void setupAnim(State s){
        super.setupAnim(s);
        int i=s.poseIndex;
        for(int j=0;j<poses.size();j++)poses.get(j).visible=j==i;
        float stride=(float)Math.cos(s.walkAnimationPos*.6662)*Math.min(1,s.walkAnimationSpeed);
        if(names.get(i).startsWith("custom/")){SpecimenMotion.animate(names.get(i).substring(7),skeletons.get(i),s);return;}
        if(LegacyMotion.apply(names.get(i),skeletons.get(i),s)){
            if(EchoModel.ENABLED&&names.get(i).startsWith("SCP096"))EchoModel.animate(skeletons.get(i),s);
            return;
        }
        for(var m:motions.get(i)){
            if(m.head){
                m.part.yRot+=Mth.clamp(s.yRot,-50,50)*Mth.DEG_TO_RAD;
                m.part.xRot+=s.xRot*Mth.DEG_TO_RAD;
            }else if(m.wing)m.part.zRot+=m.side*.55f*(float)Math.sin(s.ageInTicks*.75);
            else m.part.xRot+=m.side*stride*.48f;
        }
    }
    static final class Renderer extends MobRenderer<Specimen,State,LockdownModel> {
        final Identifier skin;
        static final Identifier ACTIVE=Sector.id("textures/entity/ld_shy_guy_active.png");
        Renderer(EntityRendererProvider.Context ctx,Lockdown.Creature d){
            super(ctx,new LockdownModel(ctx.bakeLayer(layer(d.key())),d),d.width()*.56f);
            skin=d.model().startsWith("custom/")?Sector.id("textures/entity/sector_"+d.key()+".png"):EchoModel.use(d.key())?Sector.id("textures/entity/echo.png"):Sector.id("textures/entity/ld_"+d.key()+".png");
        }
        @Override public State createRenderState(){return new State();}
        @Override public Identifier getTextureLocation(State state){return state.hunting&&!EchoModel.ENABLED?ACTIVE:skin;}
        @Override public void extractRenderState(Specimen m,State s,float partial){
            super.extractRenderState(m,s,partial);
            var viewer=net.minecraft.client.Minecraft.getInstance().player;
            if(viewer!=null&&(m.kind.equals("ld_scp966")||m.kind.equals("ld_spec_ghost")||m.kind.equals("ld_deviant"))){
                s.isInvisible=s.isInvisibleToPlayer=!LockdownAI.canSee(m,viewer);
            }
            s.rising=m.kind.equals("ld_plague_zombie")&&m.isShiftKeyDown();
            s.attack=m.getAttackAnim(partial);
            s.attacking=m.isAggressive();s.swinging=m.swinging;s.grounded=m.onGround();
            s.healing=m.kind.equals("ld_scp_2295")&&m.isShiftKeyDown();
            s.hunting=m.kind.equals("echo")&&m.isSprinting();
            s.poseIndex=switch(m.kind){
                case "echo" -> s.hunting?3:m.isShiftKeyDown()?2:m.isResting096()?1:0;
                case "ld_scp_josie" -> s.walkAnimationSpeed<.05?1:0;
                case "ld_scp_3199" -> m.isAggressive()?1:0;
                case "ld_pterodactyl" -> m.onGround()?0:1;
                case "ld_scp4307","ld_bananazilla" -> m.isInWater()?1:0;
                default -> 0;
            };
            if(m.kind.equals("sentinel"))s.scale*=.62f;
            if(m.kind.equals("ld_scp3199hatchling"))s.scale*=.35f;
        }
    }
}

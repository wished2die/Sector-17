package dev.sector17;

import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

@Mod(value=Sector.ID,dist=Dist.CLIENT)
public final class FieldClient {
    static final KeyMapping.Category CAT = new KeyMapping.Category(Sector.id("field"));
    static final KeyMapping MENU=key("menu",GLFW.GLFW_KEY_K), READ=key("read",GLFW.GLFW_KEY_G),
        BLINK=key("blink",GLFW.GLFW_KEY_B), DASH=key("dash",GLFW.GLFW_KEY_R), TREE=key("tree",GLFW.GLFW_KEY_J),
        PULSE=key("pulse",GLFW.GLFW_KEY_H);
    static CompoundTag data=new CompoundTag();
    static int held, eye, evade;
    static boolean filter=false;
    static final Identifier GRADE=Sector.id("sector");
    static final int AQUA=0xff62e5cb, TEXT=0xffe6f4f4, GOLD=0xffffc461, FADE=0xff99adb7, RED=0xffff7368;
    static int value(String k) {return data.getIntOr(k,0);}
    static boolean flag(String k) {return data.getBooleanOr(k,false);}
    static KeyMapping key(String k,int code) { return new KeyMapping("key.scpsurvival."+k,code,CAT); }
    static String label(KeyMapping key) {return key.getTranslatedKeyMessage().getString();}
    public FieldClient(IEventBus mod) {
        mod.addListener(this::keys);
        mod.addListener(this::renderers);
        mod.addListener(StoreTransition::register);
        mod.addListener(LockdownModel::layers);
        mod.addListener(LDMenuScreen::register);
        mod.addListener(this::packets);
        NeoForge.EVENT_BUS.addListener(this::tick);
        NeoForge.EVENT_BUS.addListener(this::overlay);
        NeoForge.EVENT_BUS.addListener(SectorMenu::opening);
        NeoForge.EVENT_BUS.addListener(MenuAtmosphere::background);
        NeoForge.EVENT_BUS.addListener(InventoryBackdrop::beforeScreen);
        NeoForge.EVENT_BUS.addListener(FrontEnd::hud);
        if (ModList.get().isLoaded("modonomicon")) {
            NeoForge.EVENT_BUS.addListener(ArchiveGuide::renderPageTurn);
        }
        NeoForge.EVENT_BUS.addListener(this::tilt);
    }
    void keys(RegisterKeyMappingsEvent event) {
        event.registerCategory(CAT);
        for (var k:new KeyMapping[]{MENU,READ,BLINK,DASH,TREE,PULSE}) event.register(k);
    }
    void packets(RegisterClientPayloadHandlersEvent event) {
        event.register(Link.State.TYPE,(msg,ctx) -> {
            var mc=Minecraft.getInstance();
            data=msg.data();
            MenuArchive.sync(mc,data);
            eye=value("blink");
            evade=value("evade");
            int screen = value("screen");
            if (screen <= 0 || mc.player == null) return;
            switch (screen) {
                case 91, 92, 93, 97, 98 -> { mc.setScreen(new LDControls(data)); return; }
                case 94 -> { mc.setScreen(new LDRecipeBook()); return; }
                case 95, 96 -> { mc.setScreen(new LockdownArchive(data)); return; }
            }
            if (screen == 2 && ModList.get().isLoaded("modonomicon") && ArchiveGuide.open()) return;
            mc.setScreen(new Tablet(screen));
        });
    }
    void renderers(EntityRenderersEvent.RegisterRenderers e) {
        Sector.mobs.forEach((name,type) -> {
            var def=LockdownModel.definition(name);
            if(def!=null) e.registerEntityRenderer(type.get(),ctx -> new LockdownModel.Renderer(ctx,def));
            else e.registerEntityRenderer(type.get(),ctx -> new Model(ctx,name));
        });
    }
    static final class Model extends HumanoidMobRenderer<Specimen,HumanoidRenderState,HumanoidModel<HumanoidRenderState>> {
        final Identifier skin;
        Model(EntityRendererProvider.Context ctx,String name) {
            super(ctx,new HumanoidModel<HumanoidRenderState>(ctx.bakeLayer(ModelLayers.ZOMBIE)){
                @Override public void setupAnim(HumanoidRenderState state){
                    super.setupAnim(state);
                    if(name.equals("echo") && state.isCrouching){
                        head.xRot=.6f+(float)Math.sin(state.ageInTicks*.67f)*.075f;
                        leftArm.xRot=rightArm.xRot=-2.35f;
                        leftArm.yRot=.63f;
                        rightArm.yRot=-.63f;
                    }
                }
            },.42f);
            skin=Sector.id("textures/entity/"+name+".png");
        }
        public HumanoidRenderState createRenderState(){return new HumanoidRenderState();}
        public Identifier getTextureLocation(HumanoidRenderState state){return skin;}
        @Override public void extractRenderState(Specimen m,HumanoidRenderState state,float partial) {
            super.extractRenderState(m,state,partial);
            if(m.kind.equals("echo")){state.scale*=1.2f;state.isCrouching=m.isShiftKeyDown();}
            if(m.kind.equals("swarm")) state.scale*=.44f;
        }
    }
    static void send(int action){if(Minecraft.getInstance().player!=null && Minecraft.getInstance().getConnection()!=null)ClientPacketDistributor.sendToServer(new Link.Input(action));}
    void tick(ClientTickEvent.Post e) {
        InventoryBackdrop.cleanup();
        StoreTransition.cleanup();
        var mc=Minecraft.getInstance();
        boolean dark=filter && mc.level!=null && mc.player!=null &&
            (flag("near") || flag("plague") || flag("heart") || flag("travel"));
        var renderer=mc.gameRenderer;
        if (dark && renderer.currentPostEffect()==null) renderer.setPostEffect(GRADE);
        if (!dark && GRADE.equals(renderer.currentPostEffect())) renderer.clearPostEffect();
        if (mc.player==null || mc.level==null) {
            held=eye=evade=0;
            data=new CompoundTag();
            return;
        }
        if (value("sprintCD")>0 && !mc.player.isCreative()) mc.player.setSprinting(false);
        if (eye>0)eye--;
        if (evade>0)evade--;
        if (mc.screen==null && MENU.consumeClick()) mc.setScreen(new Tablet(1));
        if (mc.screen==null && READ.isDown()) {
            if ((held++%3)==0)send(1);
        } else if(held>0){held=0;send(2);}
        if (mc.screen!=null)return;
        if (BLINK.consumeClick())send(3);
        if (DASH.consumeClick())send(4);
        if(mc.screen==null && TREE.consumeClick())mc.setScreen(new Constellation());
        if (PULSE.consumeClick())send(6);
    }
    void tilt(ViewportEvent.ComputeCameraAngles e) {
        if (evade>0) e.setRoll(e.getRoll()+(float)Math.sin(evade*Math.PI/10)*18);
    }
    static void meter(GuiGraphics g,int x,int y,int w,int progress,int max,int color) {
        g.fill(x,y,x+w,y+3,0xff293a42);
        g.fill(x,y,x+Math.clamp(w*progress/Math.max(1,max),0,w),y+3,color);
    }
    void overlay(RenderGuiEvent.Post event) {
        StoreTransition.fade(event.getGuiGraphics());
        var mc=Minecraft.getInstance();
        if(mc.player==null || mc.player.isSpectator() || data.isEmpty() || mc.options.hideGui)return;
        GuiGraphics g=event.getGuiGraphics();
        int w=g.guiWidth(),h=g.guiHeight();
        if(flag("near")){
            int size=Math.min(eye,6-eye)*h/6;
            if(size>0){g.fill(0,0,w,size+1,0xff030608);g.fill(0,h-size,w,h,0xff030608);}
        }
        if(mc.screen!=null || mc.getDebugOverlay().showDebugScreen())return;
        if(flag("near") || flag("plague") || flag("heart")) {
            int a=flag("near") ? 0x30030013:0x23092618;
            g.fillGradient(0,0,w,h/4,a,0);g.fillGradient(0,h*3/4,w,h,0,a);
        }
        g.fill(5,5,109,39,0xcb0a141c);
        g.fill(5,5,7,39,AQUA);
        g.drawString(mc.font,"ВЫН  "+value("stamina")+" / "+Profile.stamina(data),11,9,GOLD,false);
        meter(g,11,19,91,value("stamina"),Profile.stamina(data),GOLD);
        g.drawString(mc.font,"ЭН   "+value("energy")+" / "+Profile.energy(data),11,24,AQUA,false);
        meter(g,11,34,91,value("energy"),Profile.energy(data),AQUA);
        int y=43;
        for(String status:new String[]{flag("heart")?"СЕРДЦЕ":"",flag("plague")?"ЧУМА":"",
            value("boost")>0?"АДРЕНАЛИН "+value("boost")/20+"с":"",
            value("head")+value("arms")+value("body")+value("legs")>0?"ТРАВМА  ["+label(MENU)+"]":"",
            value("fractures")!=0?"ПЕРЕЛОМ  [M]":""})
            if(!status.isEmpty()){g.drawString(mc.font,status,8,y,status.startsWith("ПРО")?AQUA:RED);y+=11;}
        if(flag("near")) {
            int c=value("eye")>=90?RED:GOLD;
            g.drawCenteredString(mc.font,"173   /   "+label(BLINK)+"  моргнуть",w/2,18,c);
            meter(g,w/2-48,30,96,120-value("eye"),120,c);
        }
        if (mc.hitResult instanceof BlockHitResult hit && mc.level.getBlockState(hit.getBlockPos()).getBlock() instanceof LabBlock b) {
            String hint=b.topic>=0?label(READ)+"  /  "+(b.camera?"Извлечь":"Изучить")+" · "+Sector.NAMES[b.topic]
                :b.camera?"Запись изъята":b.getName().getString();
            g.drawCenteredString(mc.font,hint,w/2,h/2+17,TEXT);
            if(value("scan")>0)meter(g,w/2-55,h/2+29,110,value("scan"),value("duration"),AQUA);
        }
    }
}

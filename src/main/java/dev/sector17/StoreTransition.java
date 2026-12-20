package dev.sector17;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;

// Retain the last frame on the GPU. Vanilla still acknowledges chunk readiness.
final class StoreTransition extends LevelLoadingScreen {
    private static StoreTransition fading;
    private static int sequence;
    private final net.minecraft.resources.Identifier frame=Sector.id("store_frame_"+sequence++);
    private long start;
    private final int w,h;
    static void register(RegisterDimensionTransitionScreenEvent event){
        event.registerConditionalEffect(Expeditions.SHOP,Level.OVERWORLD,StoreTransition::new);
        event.registerConditionalEffect(Level.OVERWORLD,Expeditions.SHOP,StoreTransition::new);
    }
    StoreTransition(LevelLoadTracker tracker,Reason reason){
        super(tracker,reason);
        var mc=Minecraft.getInstance();
        var target=mc.getMainRenderTarget();
        w=target.width;h=target.height;
        var texture=new DynamicTexture("Store threshold",w,h,false);
        mc.getTextureManager().register(frame,texture);
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
            target.getColorTexture(),texture.getTexture(),0,0,0,0,0,w,h);
    }
    private void draw(GuiGraphics g,int alpha){
        g.blit(RenderPipelines.GUI_TEXTURED,frame,0,0,0,h,g.guiWidth(),g.guiHeight(),w,-h,w,h,alpha<<24|0xffffff);
    }
    @Override public void renderBackground(GuiGraphics g,int x,int y,float t){}
    @Override public void render(GuiGraphics g,int x,int y,float t){draw(g,255);}
    @Override public void removed(){
        if(fading!=null)fading.release();
        fading=this;start=Util.getMillis();
        super.removed();
    }
    private void release(){
        Minecraft.getInstance().getTextureManager().release(frame);fading=null;
    }
    static void fade(GuiGraphics g){
        if(fading==null)return;
        float t=Math.clamp((Util.getMillis()-fading.start)/320f,0f,1f);
        if(t<1)fading.draw(g,Math.round(255*(1-t*t*(3-2*t))));
    }
    static void cleanup(){
        if(fading!=null&&(Minecraft.getInstance().level==null||Util.getMillis()-fading.start>500))fading.release();
    }
}

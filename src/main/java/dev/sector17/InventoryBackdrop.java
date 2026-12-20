package dev.sector17;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.event.ScreenEvent;

final class InventoryBackdrop {
    private static final long FADE_MS=260;
    private static final net.minecraft.resources.Identifier FRAME=Sector.id("inventory_live_frame");
    private static Screen active;
    private static long opened;
    private static DynamicTexture sharp;
    private static int width,height;

    private InventoryBackdrop() {}

    static void beforeScreen(ScreenEvent.Render.Pre event){
        var mc=Minecraft.getInstance();
        var screen=event.getScreen();
        if(!(screen instanceof AbstractContainerScreen<?>)||!screen.isInGameUi()||mc.level==null
            ||mc.options.getMenuBackgroundBlurriness()<1){
            clear(mc);
            return;
        }
        long now=Util.getMillis();
        if(active!=screen){
            active=screen;
            opened=now;
        }
        float progress=Math.clamp((now-opened)/(float)FADE_MS,0,1);
        int alpha=Math.round(255*(1-progress*progress*(3-2*progress)));
        if(alpha==255)return;
        var g=event.getGuiGraphics();
        g.nextStratum();
        g.blurBeforeThisStratum();
        if(alpha==0){
            release(mc);
            return;
        }
        var target=mc.getMainRenderTarget();
        if(sharp==null||width!=target.width||height!=target.height){
            release(mc);
            width=target.width;
            height=target.height;
            sharp=new DynamicTexture("Inventory live frame",width,height,false);
            mc.getTextureManager().register(FRAME,sharp);
        }
        // Blend this frame's sharp world over the vanilla blur before the slots are rendered.
        // A fresh copy on every fade frame keeps moving objects visible throughout the transition.
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(
            target.getColorTexture(),sharp.getTexture(),0,0,0,0,0,width,height);
        g.blit(RenderPipelines.GUI_TEXTURED,FRAME,0,0,0,height,g.guiWidth(),g.guiHeight(),
            width,-height,width,height,(alpha<<24)|0xffffff);
    }

    static void cleanup(){
        var mc=Minecraft.getInstance();
        if(mc.level==null||!(mc.screen instanceof AbstractContainerScreen<?>))clear(mc);
    }

    private static void clear(Minecraft mc){
        active=null;
        release(mc);
    }

    private static void release(Minecraft mc){
        if(sharp==null)return;
        mc.getTextureManager().release(FRAME);
        sharp=null;
    }
}

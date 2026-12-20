package dev.sector17;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

final class LDMenuScreen extends AbstractContainerScreen<LDMenu> {
    static void register(RegisterMenuScreensEvent event){
        event.register(LDMenu.DESK.get(),LDMenuScreen::new);
        event.register(LDMenu.PRESS.get(),LDMenuScreen::new);
        event.register(LDMenu.CABINET.get(),LDMenuScreen::new);
    }
    LDMenuScreen(LDMenu menu,Inventory inv,Component name){
        super(menu,inv,name);
        imageWidth=menu.press?176:166;imageHeight=menu.press?166:menu.storage.getContainerSize()==12?158:138;
    }
    @Override protected void init(){
        super.init();
        if(menu.press)addRenderableWidget(Button.builder(Component.literal("Craft the document"),
            b->minecraft.gameMode.handleInventoryButtonClick(menu.containerId,0))
            .bounds(leftPos+26,topPos+166,124,20).build());
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y){}
    @Override protected void renderBg(GuiGraphics g,float t,int x,int y){
        if(menu.press)g.blit(RenderPipelines.GUI_TEXTURED,Sector.id("textures/gui/lockdown/crafter.png"),leftPos,topPos,0,0,176,166,256,256);
        else {
            g.fill(leftPos,topPos,leftPos+imageWidth,topPos+imageHeight,0xffc6c6c6);
            for(var slot:menu.slots){
                int sx=leftPos+slot.x,sy=topPos+slot.y;
                g.blit(RenderPipelines.GUI_TEXTURED,Sector.id("textures/gui/lockdown/grey_slot.png"),sx-1,sy-1,0,0,18,18,18,18);
            }
        }
    }
    @Override public void render(GuiGraphics g,int x,int y,float t){
        super.render(g,x,y,t);renderTooltip(g,x,y);
    }
}

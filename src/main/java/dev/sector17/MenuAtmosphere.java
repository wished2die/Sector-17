package dev.sector17;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.event.ScreenEvent;

final class MenuAtmosphere {
    private static final int WIDTH=1672, HEIGHT=941;
    private static final Identifier BACKDROP=Sector.id("textures/gui/site17_night.png");
    private static final Identifier MIST=texture("mist");
    private static final Identifier GLOW=texture("glow");
    private static final Identifier SPRUCE=texture("spruce");
    private static final int FRAME_WIDTH=112,FRAME_HEIGHT=144,FRAME_COLUMNS=12,FRAME_ROWS=6;

    private record Lantern(int x,int y,int radius,int wick,double phase) {}
    private static final Lantern[] LANTERNS={
        new Lantern(962,497,150,22,0.3),
        new Lantern(1229,626,70,13,1.8),
        new Lantern(1361,515,95,16,3.8),
        new Lantern(1409,544,55,10,2.1),
        new Lantern(1439,565,40,9,5.9),
        new Lantern(1494,481,140,21,4.6)
    };

    private MenuAtmosphere() {}
    private static Identifier texture(String name){return Sector.id("textures/gui/night/"+name+".png");}

    static void draw(GuiGraphics g,int w,int h,int shade){
        float scale=Math.max(w/(float)WIDTH,h/(float)HEIGHT);
        double time=Util.getMillis()/1000.0;
        var pose=g.pose();
        pose.pushMatrix();
        pose.translate((w-WIDTH*scale)/2,(h-HEIGHT*scale)/2);
        pose.scale(scale);
        sprite(g,BACKDROP,0,0,WIDTH,HEIGHT,WIDTH,HEIGHT,0xffffffff);
        mist(g,time,41,300,326,1050,275,0x748dae,125);
        mist(g,time,29,610,530,1150,265,0x90abc1,170);
        spruce(g,time,554,655,185,0xff87a1ac,17);
        spruce(g,time,1638,870,247,0xff818e9e,39);
        mist(g,time,37,310,675,1460,241,0x99aebe,145);
        for(var lantern:LANTERNS) drawLantern(g,lantern,time);
        pose.popMatrix();
        if(shade!=0)g.fill(0,0,w,h,shade);
    }

    private static void mist(GuiGraphics g,double time,int seconds,int x,int y,int w,int h,int color,int opacity){
        for(int layer=0;layer<2;layer++){
            double phase=(time/seconds+layer*.5)%1;
            double alpha=Math.sin(Math.PI*phase);
            int dx=(int)Math.round((phase-.5)*380);
            int dy=(int)Math.round(Math.sin(time*.19+layer*2)*9);
            sprite(g,MIST,x+dx,y+dy,w,h,512,128,((int)(opacity*alpha*alpha)<<24)|color);
        }
    }

    private static void spruce(GuiGraphics g,double time,int x,int y,int height,int tint,int offset){
        int frame=Math.floorMod((int)(time*12)+offset,FRAME_COLUMNS*FRAME_ROWS);
        int width=height*FRAME_WIDTH/FRAME_HEIGHT;
        g.blit(RenderPipelines.GUI_TEXTURED,SPRUCE,x-width/2,y-height,
            frame%FRAME_COLUMNS*FRAME_WIDTH,frame/FRAME_COLUMNS*FRAME_HEIGHT,width,height,
            FRAME_WIDTH,FRAME_HEIGHT,FRAME_WIDTH*FRAME_COLUMNS,FRAME_HEIGHT*FRAME_ROWS,tint);
    }

    private static void drawLantern(GuiGraphics g,Lantern lamp,double time){
        double t=time+lamp.phase();
        double slow=.5+.5*Math.sin(t*2.35);
        double sputter=Math.pow(.5+.5*Math.sin(t*1.36),9)*(.5+.5*Math.sin(t*15.1));
        int glow=(int)(25+32*slow+15*Math.sin(t*5.2)*Math.sin(t*3.1));
        int dim=(int)(8+133*sputter+26*(1-slow));
        int r=lamp.radius(), wick=lamp.wick();
        sprite(g,GLOW,lamp.x()-r/2,lamp.y()-r/2,r,r,128,128,(glow<<24)|0xffa45c);
        sprite(g,GLOW,lamp.x()-wick/2,lamp.y()-wick/2,wick,wick,128,128,(dim<<24)|0x2a1816);
    }

    private static void sprite(GuiGraphics g,Identifier art,int x,int y,int w,int h,int sw,int sh,int tint){
        g.blit(RenderPipelines.GUI_TEXTURED,art,x,y,0,0,w,h,sw,sh,sw,sh,tint);
    }

    static void background(ScreenEvent.Render.Background event){
        var screen=event.getScreen();
        if(screen instanceof SectorMenu||screen instanceof StoreTransition||screen instanceof ChatScreen)return;
        var g=event.getGuiGraphics();
        if(screen instanceof AbstractContainerScreen<?> container){
            // Preserve slot backgrounds. Paint the four visible margins around the panel.
            int left=Math.clamp(container.getGuiLeft(),0,screen.width);
            int right=Math.clamp(container.getGuiLeft()+container.getXSize(),left,screen.width);
            int top=Math.clamp(container.getGuiTop(),0,screen.height);
            int bottom=Math.clamp(container.getGuiTop()+container.getYSize(),top,screen.height);
            margin(g,screen.width,screen.height,0,0,screen.width,top);
            margin(g,screen.width,screen.height,0,bottom,screen.width,screen.height);
            margin(g,screen.width,screen.height,0,top,left,bottom);
            margin(g,screen.width,screen.height,right,top,screen.width,bottom);
        }else draw(g,screen.width,screen.height,0x85070c14);
    }

    private static void margin(GuiGraphics g,int w,int h,int x,int y,int right,int bottom){
        if(x>=right||y>=bottom)return;
        g.enableScissor(x,y,right,bottom);
        draw(g,w,h,0x98070c14);
        g.disableScissor();
    }
}

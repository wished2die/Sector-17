package dev.sector17;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.*;

final class FrontEnd {
    static AbstractWidget hover;
    static boolean accepts(Screen s){
        return s.getClass()==TitleScreen.class || s instanceof PauseScreen p && p.showsPauseMenu();
    }
    static void hud(RenderGuiEvent.Pre event){
        if(Minecraft.getInstance().screen instanceof Tablet)event.setCanceled(true);
    }
    static void init(ScreenEvent.Init.Post e){
        var s=e.getScreen();
        if (!(s instanceof TitleScreen) || !accepts(s)) return;
        if (ModList.get().isLoaded("fancymenu") && FancyArchiveMenu.addButtons(e)) return;
        e.addListener(Button.builder(Component.literal("АРХИВ ДАННЫХ"), b -> openArchive(s))
            .bounds(0, 0, 180, 18).build());
    }
    static void openArchive(Screen previous) {
        var archive = new Tablet(1);
        archive.tab = 3;
        archive.previous = previous;
        Minecraft.getInstance().setScreen(archive);
    }
    static String key(AbstractWidget b){
        return b.getMessage().getContents() instanceof TranslatableContents t?t.getKey():b.getMessage().getString();
    }
    static int order(AbstractWidget b){
        return switch(key(b)){
            case "menu.singleplayer","menu.returnToGame"->0;
            case "АРХИВ ДАННЫХ"->1;
            case "menu.multiplayer"->2;
            case "menu.options"->3;
            case "menu.quit","menu.returnToMenu","menu.disconnect"->10;
            default->5;
        };
    }
    static void render(ScreenEvent.Render.Pre e){
        var s=e.getScreen();
        if (s instanceof TitleScreen && ModList.get().isLoaded("fancymenu") && FancyArchiveMenu.isConfigured()) return;
        if(!accepts(s))return;
        var list=s.children().stream().filter(c->c instanceof AbstractWidget w && w.visible && c instanceof Button)
            .map(c->(AbstractWidget)c).sorted(Comparator.comparingInt(FrontEnd::order)).toList();
        if(list.isEmpty())return;
        e.setCanceled(true);
        var g=e.getGuiGraphics();var font=Minecraft.getInstance().font;
        int w=s.width,h=s.height;
        long ms=System.currentTimeMillis();
        boolean title=s instanceof TitleScreen;
        if(title){
            int span=Math.max(w+32,h*1100/680+24),tall=span*680/1100;
            g.blit(RenderPipelines.GUI_TEXTURED,Sector.id("textures/gui/corridor.png"),(w-span)/2+(int)(11*Math.sin(ms*.00022)),(h-tall)/2,0,0,span,tall,1100,680,1100,680);
        }
        g.fill(0,0,w,h,ms%6900<90?0x99030202:0x64030605);
        for(int i=0;i<h;i+=3)g.fill(0,i,w,i+1,0x22000000);
        int x=title?w/12:Math.max(14,w/2-106),y=title?h/8:25;
        int step=Math.clamp((h-y-65)/list.size(),12,22);
        g.fill(x-13,y-12,x+210,y+46+step*list.size(),0xbc0a100f);
        g.fill(x-13,y-12,x-11,y+46+step*list.size(),0xffb8955b);
        g.drawString(font,title?"SCP FOUNDATION    //    SITE 17":"ПРОТОКОЛ ПАУЗЫ",x,y,0xffd5c398,false);
        g.drawString(font,title?"ТЕРМИНАЛ   03     •     АРХИВ":"СИСТЕМА ПРИОСТАНОВЛЕНА",x,y+15,0xff87a495,false);
        AbstractWidget now=null;
        for(var b:list){
            String label=switch(key(b)){
                case "menu.singleplayer"->"НАЧАТЬ ЭКСПЕДИЦИЮ";
                case "menu.options"->"НАСТРОЙКИ ТЕРМИНАЛА";
                case "menu.quit"->"ВЫЙТИ ИЗ СИСТЕМЫ";
                case "menu.returnToGame"->"ПРОДОЛЖИТЬ";
                default->b.getMessage().getString().toUpperCase(Locale.ROOT);
            };
            int yy=y+36+list.indexOf(b)*step;
            b.setRectangle(200,step,x,yy);
            boolean over=b.active && b.isMouseOver(e.getMouseX(),e.getMouseY());
            if(over)now=b;
            g.drawString(font,(over?"> ":"  ")+font.plainSubstrByWidth(label,182),x,yy+(step-8)/2,!b.active?0xff737568:over?0xffffbd5e:0xffced7c8,false);
        }
        if(now!=null&&now!=hover)Tablet.sound("relay");hover=now;
        g.drawString(font,title?"S17  /  0.3.0     •     LOCAL":"СЕТЬ   /   "+Tablet.MODES[FieldClient.value("grid")],x,h-17,0xffb8b29a,false);
    }
}

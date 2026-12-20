package dev.sector17;

import com.google.gson.JsonObject;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

final class LockdownArchive extends Screen {
    static final JsonObject DOCS=Lockdown.read("documents",JsonObject.class);
    static final JsonObject INFO=Lockdown.read("general",JsonObject.class);
    static final int[] saved=new int[2];
    final List<String> entries;
    final boolean general;
    int selected,first,scroll,offset;
    List<FormattedCharSequence> lines=List.of();
    LockdownArchive(CompoundTag data){
        super(Component.literal("SCP · Lockdown"));
        general=data.getIntOr("screen",0)==95;
        entries=general?List.copyOf(INFO.keySet()):Lockdown.DATA.tokens().values().stream()
            .filter(n->data.getBooleanOr("ld_"+n,false)).sorted().toList();
        selected=general?-1:entries.indexOf(data.getStringOr("ldPage",""));
        first=selected<0?saved[general?1:0]:selected;
    }
    int rows(){return Math.max(1,(height-3)/20);}
    int visible(){return Math.max(1,(height-18)/18);}
    @Override protected void init(){
        offset=general?Math.min(width/2,entries.stream().mapToInt(font::width).max().orElse(60)+32):60;
        first=Math.clamp(first,0,Math.max(0,entries.size()-rows()));
        for(int i=first;i<Math.min(entries.size(),first+rows());i++){
            int index=i;
            var text=entries.get(i);
            addRenderableWidget(Button.builder(Component.literal(text),button->{selected=index;scroll=0;load();})
                .bounds(general?3:0,3+(i-first)*20,Math.min(offset-5,font.width(text)+10),20).build());
        }
        load();
    }
    void load(){
        String body=entries.isEmpty()?"Используйте жетон, чтобы открыть запись об объекте.":selected<0?"":(general?INFO:DOCS).get(entries.get(selected)).getAsString();
        lines=font.split(Component.literal(body),Math.max(48,width-offset-6));
        scroll=Math.clamp(scroll,0,Math.max(0,lines.size()-visible()));
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        int step=(int)Math.signum(dy);
        if(x<offset){
            first=Math.clamp(first-step,0,Math.max(0,entries.size()-rows()));
            saved[general?1:0]=first;rebuildWidgets();
        }else scroll=Math.clamp(scroll-step*2,0,Math.max(0,lines.size()-visible()));
        return true;
    }
    @Override public void render(GuiGraphics g,int x,int y,float t){
        super.render(g,x,y,t);
        for(int i=scroll;i<Math.min(lines.size(),scroll+visible());i++)
            g.drawString(font,lines.get(i),offset,18+(i-scroll)*18,0xffffffff,true);
    }
    @Override public boolean isPauseScreen(){return false;}
}

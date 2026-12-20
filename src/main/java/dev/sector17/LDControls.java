package dev.sector17;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

final class LDControls extends Screen {
    static final String[] MODES={"Rough","Coarse","1 to 1","Fine","Very fine"};
    final int id;
    final List<LDStation.Choice> choices;
    boolean enabled;
    int selected,first;
    EditBox range;
    String url,caption;
    LDControls(CompoundTag data){
        super(Component.literal("SCP Lockdown"));
        id=data.getIntOr("screen",0);
        url=data.getStringOr("pcUrl","");caption=data.getStringOr("pcCaption","");
        enabled=data.getBooleanOr("ldSwitch",false);
        selected=id==92?0:data.getIntOr("ldSetting",0);
        choices=id==92?LDStation.choices():List.of();
    }
    void button(int x,int y,String text,boolean active,Runnable click){
        var label=Component.literal(text).withColor(active?0xffffa0:0xa0a0a0);
        addRenderableWidget(Button.builder(label,b->click.run()).bounds(x,y,font.width(text)+(id==91&&y==height/2||id==92&&x==20?8:10),20).build());
    }
    void submit(int value){FieldClient.send(30000+value);onClose();}
    @Override protected void init(){
        int x=width/2,y=height/2;
        if(id==97){
            var field=new EditBox(font,x-140,y-20,280,18,Component.literal("URL"));
            field.setMaxLength(128);field.setValue(url);field.setResponder(v->url=v);
            addRenderableWidget(field);setInitialFocus(field);
            var text=new EditBox(font,x-100,y+20,200,18,Component.literal("Текст"));
            text.setMaxLength(128);text.setValue(caption);text.setResponder(v->caption=v);
            addRenderableWidget(text);
            button(x-100,y+40,"Отмена",false,this::onClose);
            button(x+60,y+40,"OK",true,()->{
                if(url.isBlank())return;
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new Link.Computer(url,caption));
                onClose();
            });
        }else if(id==98){
            int index=0;
            for(var key:LockdownItem.DESTINATIONS){
                int k=index++;
                if(key!=minecraft.level.dimension())button(x,20*index,key.identifier().getPath(),false,()->submit(k));
            }
        }else if(id==91){
            int left=x-16-font.width("Rough")-font.width("Coarse")-16;
            for(int i=0;i<5;i++){
                int k=i;button(left,y,MODES[i],k==selected,()->{selected=k;rebuildWidgets();});
                left+=font.width(MODES[i])+8;
            }
            String text=enabled?"Соответствовать словарю":"Не соответствовать словарю";
            button(x-font.width(text)/2-5,y+40,text,enabled,()->{enabled=!enabled;rebuildWidgets();});
            button(x-15,y+60,"Активировать",false,()->submit(selected+(enabled?5:0)));
        }else if(id==92){
            for(int i=first;i<Math.min(choices.size(),first+rows());i++){
                int k=i;button(20,20*(i-first+1),choices.get(i).label(),selected==i,()->{selected=k;rebuildWidgets();});
            }
            button(x,y,"Налить",false,()->submit(selected));
        }else{
            range=new EditBox(font,x+10,y,30,16,Component.literal("Радиус"));
            range.setMaxLength(3);range.setFilter(v->v.matches("[0-9]*"));
            range.setValue(String.valueOf(selected));
            range.setResponder(v->{if(!v.isEmpty())selected=Math.clamp(Integer.parseInt(v),1,50);});
            addRenderableWidget(range);
            button(x+10,y+20,enabled?"On":"Off",enabled,()->{enabled=!enabled;rebuildWidgets();});
        }
    }
    int rows(){return Math.max(1,height/20-1);}
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(id!=92)return super.mouseScrolled(x,y,dx,dy);
        first=Math.clamp(first-(int)Math.signum(dy),0,Math.max(0,choices.size()-rows()));
        rebuildWidgets();return true;
    }
    @Override public void onClose(){
        if(id==93)FieldClient.send(30000+selected-1+(enabled?50:0));
        super.onClose();
    }
    @Override public void render(GuiGraphics g,int x,int y,float t){
        super.render(g,x,y,t);
        if(id==97){
            g.drawString(font,"URL",width/2-140,height/2-40,0xffffffff);
            g.drawString(font,"Отображаемый текст",width/2-100,height/2,0xffffffff);
        }
        if(id==98)g.drawString(font,"Destination:",40,height/4,0xffff8cfe);
        if(id==93){
            String label="Допустимый диапазон работы:";
            g.drawString(font,label,width/2-font.width(label),height/2+4,0xff4c9246);
            g.drawString(font,"Статус питания:",width/2-font.width("Статус питания:"),height/2+25,0xff4c9246);
        }
    }
    @Override public boolean isPauseScreen(){return false;}
}

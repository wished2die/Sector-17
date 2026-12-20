package dev.sector17;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import static dev.sector17.FieldClient.*;
import static dev.sector17.Talents.*;

final class Constellation extends Screen {
    private double zoom=1,dx,dy;
    private static final int GOLDEN=0xffffd477,BRASS=0xff975e39,INK=0xff100c16;
    private static final Item[] ICONS={Items.IRON_SWORD,Items.FEATHER,Items.AMETHYST_SHARD};
    Constellation(){super(Component.literal("Древо навыков"));}
    public boolean isPauseScreen(){return false;}
    private double scale(){return Math.min(width/410.,(height-64)/310.)*zoom;}
    int x(Node t){return width/2+(int)(dx+scale()*t.x());}
    int y(Node t){return height/2+17+(int)(dy+scale()*t.y());}
    int radius(){return Math.clamp((int)(11*scale()),6,14);}
    int find(double mx,double my){
        if(my<25||my>=height-30)return -1;
        for(int i=0;i<NODES.size();i++){
            Node t=NODES.get(i);
            if(Math.hypot(x(t)-mx,y(t)-my)<=radius()+2)return i;
        }
        return -1;
    }
    public boolean mouseDragged(MouseButtonEvent e,double vx,double vy){
        dx=Math.clamp(dx+vx,-180*scale(),180*scale());
        dy=Math.clamp(dy+vy,-170*scale(),170*scale());return true;
    }
    public boolean mouseScrolled(double x,double y,double h,double v){
        zoom=Math.clamp(zoom*Math.pow(1.15,v),.8,3.2);return true;
    }
    public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        int i=find(e.x(),e.y());
        if(e.button()==1){zoom=1;dx=dy=0;}
        else if(i>=0 && e.button()==0)send(100+i);
        return true;
    }
    public boolean keyPressed(KeyEvent key){if(TREE.matches(key)){onClose();return true;}return super.keyPressed(key);}
    static void disc(GuiGraphics g,int x,int y,int r,int color){
        for(int j=-r;j<=r;j++){int w=(int)Math.sqrt(r*r-j*j);g.fill(x-w,y+j,x+w+1,y+j+1,color);}
    }
    public void render(GuiGraphics g,int mx,int my,float delta){
        g.fillGradient(0,0,width,height,0xff080710,0xff1d101c);
        var random=new java.util.Random(17096);
        for(int i=0;i<width*height/390;i++){
            int u=random.nextInt(width),v=random.nextInt(height);
            g.fill(u,v,u+1,v+1,i%7==0?0xffbe9569:0xff463145);
        }
        int hover=find(mx,my);
        for(int i=1;i<NODES.size();i++){
            var t=NODES.get(i);var p=NODES.get(t.parent());
            int a=x(p),b=y(p),u=x(t)-a,v=y(t)-b,d=Math.max(Math.abs(u),Math.abs(v));
            for(int k=0;k<d;k++){
                int xx=a+u*k/d,yy=b+v*k/d;
                g.fill(xx,yy,xx+2,yy+2,has(data,i)?GOLDEN:has(data,t.parent())?BRASS:0xff493040);
            }
        }
        for(int i=0;i<NODES.size();i++){
            var t=NODES.get(i);int x=x(t),y=y(t),r=radius()+(i==0?3:0);
            boolean on=has(data,i),ready=has(data,t.parent());
            int c=i==hover?0xffffffff:on?GOLDEN:ready?BRASS:0xff57394a;
            if(on||i==hover)disc(g,x,y,r+3,0x55df913b);
            disc(g,x,y,r,c);disc(g,x,y,r-2,on?0xff632d23:INK);
            Item icon=switch(t.key()){
                case "root"->Items.NETHER_STAR;case "care"->Items.GOLDEN_APPLE;case "armor"->Items.IRON_CHESTPLATE;
                case "dash"->Items.RABBIT_FOOT;case "roll"->Items.LEATHER_BOOTS;case "parry"->Items.SHIELD;
                case "range"->Items.COMPASS;case "study"->Items.BOOK;case "anchor"->Items.ANVIL;
                case "pulse"->Items.ECHO_SHARD;case "frequency"->Items.CLOCK;case "might"->Items.IRON_AXE;
                case "economy"->Items.HONEY_BOTTLE;case "reach"->Items.WIND_CHARGE;
                default->ICONS[t.branch()];};
            g.pose().pushMatrix();g.pose().translate(x,y);g.pose().scale((r-2)/9f,(r-2)/9f);
            g.renderItem(new ItemStack(icon),-8,-8);g.pose().popMatrix();
            if(!ready)disc(g,x,y,r-2,0x990c0611);
        }
        g.fill(0,0,width,24,INK);g.fill(0,23,width,24,BRASS);
        g.drawString(font,"ДРЕВО   /   17",10,8,GOLDEN);
        g.drawString(font,"Очки  "+value("points"),width-68,8,GOLDEN);
        g.drawCenteredString(font,"Сила · Ловкость · Интеллект",width/2,8,0xffcab5a4);
        g.fill(0,height-30,width,height,INK);
        g.fill(0,height-30,width,height-29,BRASS);
        if(hover>=0){
            var t=NODES.get(hover);
            String cost=has(data,hover)?"Изучено":!has(data,t.parent())?"Нужен узел «"+NODES.get(t.parent()).title()+"»":hover==0?"Бесплатно":"1 очко";
            g.drawCenteredString(font,t.title()+"   /   "+cost,width/2,height-24,GOLDEN);
            g.drawCenteredString(font,t.effect(),width/2,height-12,0xffe6d3bc);
        }else g.drawCenteredString(font,"ЛКМ · изучить    Колесо · масштаб    ПКМ · центр",width/2,height-18,GOLDEN);
    }
}

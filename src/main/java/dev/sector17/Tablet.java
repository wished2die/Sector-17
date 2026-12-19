package dev.sector17;

import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import static dev.sector17.FieldClient.*;
import static dev.sector17.Profile.*;

final class Tablet extends Screen {
    static final int PANEL=0xff0e1921, ROW=0xff1a2c36, LINE=0xff334953, HOVER=0xff284953;
    static final String[] TABS={"Профиль","Навыки","Гид","Архив","План","Сборка"};
    static final String[] SKILL_INFO={"Здоровье и восстановление ХП","Скорость бега и отдых","Энергия и скорость изучения",
        "Уклонение · V · 20 выносливости","Рывок · R · 28 выносливости","Отбросить и проявить врагов · H · 25 энергии","Шанс отразить удар при ловкости от 5"};
    static final String[] BONUS={"Сила +2  /  Ловкость −1","Ловкость +2  /  Интеллект −1","Интеллект +2  /  Сила −1"};
    int tab,ox,oy,mx,my,book,entry;
    String hint;
    final ArrayList<Hit> buttons=new ArrayList<>();
    record Hit(int x,int y,int w,int h,Runnable fn) {
        boolean inside(double a,double b){return a>=x && b>=y && a<x+w && b<y+h;}
    }
    Tablet(int screen) {
        super(Component.literal("Сектор 17"));
        tab=switch(screen){case 2->2;case 3->5;case 4->4;case 5->6;default->0;};
    }
    public boolean isPauseScreen(){return false;}
    void txt(GuiGraphics g,String s,int x,int y,int c){g.drawString(font,s,x,y,c,false);}
    void line(GuiGraphics g,int x,int y,int w,int h,int c){g.fill(x,y,x+w,y+h,c);}
    void wrap(GuiGraphics g,String s,int x,int y,int w,int c){g.drawWordWrap(font,Component.literal(s),x,y,w,c,false);}
    void button(GuiGraphics g,int x,int y,int w,int h,String label,int color,String tip,Runnable fn) {
        var hit=new Hit(x,y,w,h,fn);
        buttons.add(hit);
        boolean over=hit.inside(mx,my);
        if(over && !tip.isEmpty())hint=tip;
        line(g,x,y,w,h,over?HOVER:ROW);
        line(g,x,y,2,h,color);
        String shortLabel=font.plainSubstrByWidth(label,w-6);
        txt(g,shortLabel,x+(w-font.width(shortLabel))/2,y+(h-8)/2,over?TEXT:color);
    }
    void go(int page){tab=page;buttons.clear();}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice) {
        for(var b:buttons) if(b.inside(e.x()-ox,e.y()-oy)){b.fn.run();return true;}
        return super.mouseClicked(e,twice);
    }
    public boolean keyPressed(KeyEvent key){
        if(MENU.matches(key)){onClose();return true;}
        return super.keyPressed(key);
    }
    public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(tab==2)book=Math.floorMod(book-(int)Math.signum(dy),Manual.HELP.length);
        if(tab==3)entry=Math.floorMod(entry-(int)Math.signum(dy),Manual.FILES.length);
        return true;
    }
    @Override public void render(GuiGraphics g,int x,int y,float tick) {
        ox=(width-308)/2;oy=(height-226)/2;mx=x-ox;my=y-oy;
        buttons.clear();
        hint="ESC  /  закрыть";
        g.pose().pushMatrix();g.pose().translate(ox,oy);
        line(g,-2,-2,312,230,0xff060d13);
        line(g,0,0,308,226,PANEL);
        line(g,0,0,308,2,AQUA);
        for(int i=0;i<3;i++)line(g,9+4*i,9,2,9,AQUA);
        txt(g,"СЕКТОР 17",26,10,TEXT);
        txt(g,"SCP  /  ИССЛЕДОВАНИЯ",102,10,FADE);
        button(g,280,6,21,15,"×",RED,"Закрыть",this::onClose);
        for(int i=0;i<TABS.length;i++){
            int t=i;
            button(g,7+i*49,26,48,16,TABS[i],i==tab?AQUA:FADE,"",()->go(t));
        }
        switch(tab){
            case 0->profile(g);
            case 1->tree(g);
            case 2->guide(g);
            case 3->archive(g);
            case 4->map(g);
            case 5->bench(g);
            case 6->coffee(g);
            case 7->films(g);
        }
        line(g,8,207,292,1,LINE);
        txt(g,font.plainSubstrByWidth(hint,287),11,213,FADE);
        g.pose().popMatrix();
    }
    void profile(GuiGraphics g){
        if(value("origin")==0) {
            txt(g,"01   /   ВЫБОР ПРОИСХОЖДЕНИЯ",11,54,AQUA);
            for (int i=1;i<=3;i++) {
                int o=i;
                int yy=75+(i-1)*32;
                button(g,11,yy,85,24,ORIGIN[i],TEXT,"Закрепить происхождение · "+ORIGIN[i],()->send(10+o));
                txt(g,BONUS[i-1],103,yy+8,FADE);
            }
            wrap(g,"Выбор сохраняется после смерти. Изменить его в этом мире нельзя.",11,179,280,GOLD);
            return;
        }
        txt(g,ORIGIN[value("origin")]+"   /   "+value("points")+" очк.",11,53,AQUA);
        txt(g,"ОПЫТ "+value("xp")+" / 100",195,53,TEXT);
        meter(g,11,65,283,value("xp"),100,AQUA);
        for(int i=0;i<3;i++)txt(g,TALENTS[i]+"  "+stat(data,i),11+96*i,78,TEXT);
        for(int i=0;i<4;i++) {
            int v=value(BODIES[i]);
            txt(g,WOUNDS[i]+" "+(v>0?"−"+v:"·"),11+i*73,97,v>0?RED:FADE);
        }
        txt(g,flag("heart")?"Сердечная недостаточность":flag("plague")?"Чума":"Жизненные показатели стабильны",11,113,
            flag("heart")||flag("plague")?RED:AQUA);
        button(g,11,130,137,19,"Перевязка",TEXT,"Снять одну травму · нужен бинт",()->send(31));
        button(g,153,130,141,19,"Дерево навыков",AQUA,"",()->go(1));
        boolean away=flag("travel");
        button(g,11,156,137,19,away?"Аварийный выход":"Найти лабораторию",GOLD,"",()->send(away?32:30));
        txt(g,flag("finding")?"Поиск…":data.contains("labX")?"X "+value("labX")+"  Z "+value("labZ"):"Метка не задана",154,161,FADE);
        button(g,11,182,137,17,"Начать экспедицию",AQUA,"Открыть руководство",()->go(2));
        button(g,153,182,141,17,FieldClient.filter?"Фильтр · вкл":"Фильтр · выкл",FADE,"Затемнение при аномалиях",()->FieldClient.filter=!FieldClient.filter);
    }
    void tree(GuiGraphics g) {
        txt(g,"РАНГИ    /    "+value("points")+" очк.",11,51,AQUA);
        txt(g,"1 ранг = 1 очко",196,51,FADE);
        for(int i=0;i<7;i++){
            int t=i,branch=i==6?1:i%3;
            int x=10+branch*97,y=i<3?69:i<6?112:154;
            String require=requirement(data,i);
            boolean done=require.equals("Изучено");
            int col=done?AQUA:require.isEmpty()?GOLD:FADE;
            if(i>=3)line(g,x+44,y-19,2,19,col);
            String name=TALENTS[i]+(i<3?" "+value(STATS[i]):"");
            button(g,x,y,92,24,name,col,SKILL_INFO[i]+" · "+(require.isEmpty()?"Купить":require),()->send(20+t));
        }
        txt(g,"Доступ",10,154,FADE);
        txt(g,"по архиву",10,166,FADE);
        txt(g,"Золото",213,154,GOLD);
        txt(g,"доступно",213,166,TEXT);
        txt(g,"Наведите на навык, чтобы узнать условия",11,190,FADE);
    }
    void guide(GuiGraphics g){
        var page=Manual.HELP[book].split("[|]");
        txt(g,"ГИД / "+(book+1)+"   "+page[0],11,54,AQUA);
        wrap(g,page[1],11,74,282,TEXT);
        txt(g,label(READ)+" · изучить    "+label(ROLL)+" · перекат    "+label(DASH)+" · рывок    "+label(PULSE)+" · импульс",11,151,GOLD);
        button(g,11,177,70,20,"< Назад",FADE,"",()->book=Math.floorMod(book-1,Manual.HELP.length));
        txt(g,(book+1)+"  /  "+Manual.HELP.length,132,183,TEXT);
        button(g,224,177,70,20,"Далее >",AQUA,"",()->book=(book+1)%Manual.HELP.length);
    }
    void archive(GuiGraphics g) {
        for(int i=0;i<Manual.FILES.length;i++) {
            int f=i;
            var id=Manual.FILES[i].split("[|]")[0];
            button(g,9+(i%4)*36,51+(i/4)*16,i==32?71:35,15,id,i==entry?GOLD:flag("seen"+id)?AQUA:FADE,"",()->entry=f);
        }
        var a=Manual.FILES[entry].split("[|]");
        txt(g,"SCP-"+a[0],161,54,AQUA);
        txt(g,a[1],161,69,GOLD);
        wrap(g,a[2],161,87,135,TEXT);
        txt(g,"Объект "+(entry+1)+" / "+Manual.FILES.length,161,189,FADE);
        button(g,84,179,68,15,"Записи",AQUA,"Просмотреть записи камер",()->go(7));
    }
    void bench(GuiGraphics g){
        txt(g,"СБОРКА   /   смотрите на станцию",11,51,AQUA);
        for(int i=0;i<Research.CRAFT.length;i++){
            int recipe=i,yy=65+i*20,need=Research.NEED[i];
            boolean known=need<0 || flag("tech"+need);
            g.renderItem(new ItemStack(Sector.item(Research.CRAFT[i])),10,yy);
            button(g,31,yy,265,17,Research.RECIPES[i],known?TEXT:FADE,
                known?"Изготовить на станции":"Закрыто · "+Sector.NAMES[need],()->send(40+recipe));
        }
    }
    void map(GuiGraphics g) {
        txt(g,"ПЛАН   /   ЛАБОРАТОРИИ",11,53,AQUA);
        for(int i=0;i<4;i++) {
            int x=12+100*(i%2),y=73+(i/2)*49;
            line(g,x,y,80,43,ROW);
            line(g,x,y,80,2,new int[]{RED,AQUA,0xffac89f5,GOLD}[i]);
            txt(g,new String[]{"Терминал","Документы","Полки","Снабжение"}[i],x+5,y+11,TEXT);
            txt(g,new String[]{"Камера","Образцы","План","Аптечка"}[i],x+5,y+26,FADE);
        }
        line(g,96,70,12,101,LINE);
        for(int i=0;i<6;i++)line(g,96,123+i*6,12,2,GOLD);
        wrap(g,"Вход сверху. Лестница в конце коридора.",204,75,90,TEXT);
        wrap(g,"Внизу камеры содержания и редкий лут.",204,125,90,GOLD);
        button(g,12,179,164,18,"Искать лабораторию",AQUA,"",()->send(30));
        if(data.contains("labX"))txt(g,"X "+value("labX")+" Z "+value("labZ"),182,184,TEXT);
    }
    void coffee(GuiGraphics g){
        txt(g,"294  /  СИНТЕЗ ЖИДКОСТИ",11,56,AQUA);
        txt(g,"Стоимость · 2 железных самородка",11,76,GOLD);
        for(int i=0;i<4;i++){
            int drink=i;
            button(g,11+(i%2)*144,100+(i/2)*31,139,26,Anomalies.LIQUIDS[i],TEXT,
                new String[]{"Тушит огонь","Снимает эффекты","Утоляет голод","Ночное зрение"}[i],()->{send(50+drink);onClose();});
        }
    }
    void films(GuiGraphics g){
        txt(g,"КАМЕРЫ   /   восстановленные записи",11,51,AQUA);
        for(int i=0;i<4;i++) {
            int y=66+i*34;
            boolean known=flag("film"+i);
            txt(g,Sector.NAMES[i],11,y,known?GOLD:FADE);
            if (known) wrap(g,Research.FILM[i],11,y+11,284,TEXT);
            else txt(g,"Карта памяти не прочитана",11,y+11,FADE);
        }
    }
}

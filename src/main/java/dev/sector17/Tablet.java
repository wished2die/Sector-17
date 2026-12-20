package dev.sector17;

import java.util.ArrayList;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.*;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import static dev.sector17.FieldClient.*;
import static dev.sector17.Profile.*;

final class Tablet extends Screen {
    static final int PH=0xffb3d1b3, INK=0xff241f1b, CARMINE=0xff842f2a, BLUE=0xff243855;
    static final String[] MODES={"NO SIGNAL","ABANDONED","POWERED","LOCKDOWN"};
    static final String[] NOTES={"Протокол содержания","Записка разведчика","Отчёт биолаборатории","Приказ о зачистке","Допрос 04","Дело D-617","Стикер техника","Схема эвакуации","Памятка МОГ","Подшивка инцидентов","Аудиозапись"};
    static final String[] LOGS={
        "Удерживать объект в непрозрачной камере. Убрать оптические приборы. Контроль вести датчиками давления. При звуках плача покинуть линию обзора.",
        "День 14. Нашли спуск под старой насосной. На бетоне свежие следы. Дежурный утверждает, что последняя группа ушла неделю назад.",
        "B1   /   Образец 08 ...\nНа внутренней стороне стекла снова появилась влага. Вытяжка ... персонал переведён в изолятор. Не касайтесь тёмных пятен.",
        "Приказ O5-██   /   02:40\nОтозвать допуски смены. Запереть шлюз B3. При потере связи с наблюдателем не открыв...\n\n[Окончание утрачено]",
        "[02:14] Д-р К.   Кто был внизу?\n[02:16] D-617   На лестнице никто.\n[02:18] Д-р К.   А на записи?\n[02:19] D-617   Там я. Но я ведь всё это время здесь.",
        "D-617    /    ПРОПАЛ\nДопуск 0   •   Блок D\nРанее закреплён за группой д-ра Воронова. Последний сигнал у грузового шлюза.",
        "4821\n\nКод B3.\nСменить после сдачи дежурства!",
        "Если турникет заблокирован, вернитесь к лестнице в боковом коридоре. Эвакуация через B1.",
        "Входите парами. Отмечайте маршрут мелом. При отказе камер проверяйте щит на B1. Вторая батарея у поста охраны.",
        "02:14   Дежурная смена покинула КПП. На пульте осталась карта второго уровня.\n02:19   Камера 04 перестала отвечать.",
        "[ПОМЕХИ] ...не открывайте шлюз... Слышите? Это идёт по вентиляции."};
    net.minecraft.world.entity.decoration.ArmorStand view;
    net.minecraft.world.entity.Entity oldCamera;
    long cameraPos=Long.MIN_VALUE;
    void release(){
        if(view!=null && minecraft.getCameraEntity()==view)minecraft.setCameraEntity(oldCamera==null||oldCamera.isRemoved()?minecraft.player:oldCamera);
        cameraPos=Long.MIN_VALUE;view=null;oldCamera=null;
    }
    void aim(){
        long loc=data.getLongOr("camPos"+channel,Long.MIN_VALUE);
        if(minecraft.level==null||loc==Long.MIN_VALUE||(value("cameraMask")&(1<<channel))==0){release();return;}
        if(loc==cameraPos)return;
        release();
        var pos=net.minecraft.core.BlockPos.of(loc);
        var level=minecraft.level;
        if(!level.hasChunkAt(pos))return;
        oldCamera=minecraft.getCameraEntity();
        view=new net.minecraft.world.entity.decoration.ArmorStand(level,pos.getX()+.5,pos.getY(),pos.getZ()+.5);
        // Keep a client-only viewpoint. The server player remains in the same room.
        float yaw=0;double best=-1;
        var from=net.minecraft.world.phys.Vec3.atCenterOf(pos).add(0,-.7,0);
        for(int i=0;i<16;i++){
            float a=i*22.5f;
            var ray=net.minecraft.world.phys.Vec3.directionFromRotation(16,a);
            var end=level.clip(new net.minecraft.world.level.ClipContext(from,from.add(ray.scale(17)),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,view));
            if(end.getLocation().distanceToSqr(from)>best){best=end.getLocation().distanceToSqr(from);yaw=a;}
        }
        view.snapTo(from.x,from.y-view.getEyeHeight(),from.z,yaw,28);
        cameraPos=loc;minecraft.setCameraEntity(view);
    }
    Screen previous;
    int tab,mx,my,book,entry,doc,channel,group,offset,leaf;
    long clock,play;
    float scale,ox,oy;
    String code="";
    GuiGraphics g;
    record Hit(int x,int y,int w,int h,Runnable fn){
        boolean inside(int u,int v){return u>=x&&v>=y&&u<x+w&&v<y+h;}
    }
    final ArrayList<Hit> hits=new ArrayList<>();
    Tablet(int screen){
        super(Component.literal("Сектор 17"));
        if(screen>=10){doc=screen-10;if(doc==0)entry=2;tab=doc==10?12:9;}
        else tab=switch(screen){case 2->2;case 3->5;case 4->4;case 5->6;case 6->10;case 7->11;case 8->14;default->0;};
    }
    @Override public void onClose(){minecraft.setScreen(previous);}
    public boolean isPauseScreen(){return false;}
    static void sound(String id){
        net.minecraft.client.Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Facility.FX.get(id).get(),1,.3f));
    }
    boolean paper(){return tab==2||tab==3||tab==4||tab==9;}
    protected void init(){sound(paper()?"page":"relay");}
    @Override public void removed(){release();if(paper())sound("page");}
    public void renderBackground(GuiGraphics gg,int a,int b,float d){}
    void go(int page){
        release();
        if(page==1 && minecraft.player==null)return;
        if(page==1){minecraft.setScreen(new Constellation());return;}
        tab=page;hits.clear();sound(paper()?"page":"relay");
    }
    void note(int i){doc=i;leaf=0;go(i==10?12:9);}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        int u=(int)((e.x()-ox)/scale),v=(int)((e.y()-oy)/scale);
        if(e.button()==1){go(0);return true;}
        for(var b:hits)if(b.inside(u,v)){b.fn.run();return true;}
        return super.mouseClicked(e,twice);
    }
    public boolean keyPressed(KeyEvent key){if(MENU.matches(key)){onClose();return true;}return super.keyPressed(key);}
    public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(tab==2)book=Math.floorMod(book-(int)Math.signum(dy),Manual.HELP.length);
        if(tab==3)offset=Math.clamp(offset-(int)Math.signum(dy),0,Math.max(0,rows().size()-5));
        return true;
    }
    void box(int x,int y,int w,int h,int c){g.fill(x,y,x+w,y+h,c);}
    void txt(String s,int x,int y,int c){g.drawString(font,s,x,y,c,false);}
    void wrap(String s,int x,int y,int w,int c){g.drawWordWrap(font,Component.literal(s),x,y,w,c,false);}
    void stroke(int x,int y,int u,int v,int c){
        int n=Math.max(Math.abs(x-u),Math.abs(y-v));
        for(int i=0;i<n;i++)box(x+(u-x)*i/n,y+(v-y)*i/n,1,1,c);
    }
    boolean hit(int x,int y,int w,int h,Runnable fn){
        var b=new Hit(x,y,w,h,fn);hits.add(b);return b.inside(mx,my);
    }
    void btn(int x,int y,int w,String label,Runnable fn){
        boolean h=hit(x,y,w,14,fn);
        box(x,y,w,14,0xff181b19);box(x+1,y+1,w-2,12,h?0xff79664b:paper()?0xff544e43:0xff24332e);
        box(x+1,y+1,w-2,1,h?GOLD:0xff737568);
        String t=font.plainSubstrByWidth(label,w-4);
        txt(t,x+(w-font.width(t))/2,y+3,h?GOLD:0xffeee6ce);
    }
    // Screen-space UV atlas supplied with the project. Text, controls and status are drawn separately.
    void art(String id,int x,int y,int w,int h){
        g.blit(RenderPipelines.GUI_TEXTURED,Sector.id("textures/gui/"+id+".png"),x,y,x*2,y*2,w,h,w*2,h*2,1344,756);
    }
    void contour(String id,int... edges){
        for(int i=0;i+5<edges.length;i+=3){
            int a=edges[i],n=edges[i+3]-a;
            for(int k=0;k<n;k+=2){
                int left=edges[i+1]+(edges[i+4]-edges[i+1])*k/n;
                int right=edges[i+2]+(edges[i+5]-edges[i+2])*k/n;
                int v=a+k;
                int cut=switch(id){
                    case "pda" -> v>=336?176-(v-336)*2/3:0;
                    case "paper" -> v>=348?237-(v-348):0;
                    case "journal" -> v>=334?116-(v-334):0;
                    default -> 0;
                };
                if(cut>0){
                    art(id,left,v,cut-left,Math.min(2,n-k));
                    art(id,672-cut,v,right-672+cut,Math.min(2,n-k));
                }else art(id,left,v,right-left,Math.min(2,n-k));
            }
        }
    }
    @Override public void render(GuiGraphics gg,int x,int y,float tick){
        g=gg;clock=System.currentTimeMillis();hits.clear();
        scale=Math.min(width/((tab==0||tab==9)?550f:598f),height/(tab==0?320f:357f));
        ox=(width-672*scale)/2;oy=(height-378*scale)/2;
        mx=(int)((x-ox)/scale);my=(int)((y-oy)/scale);
        if(tab==7)aim();
        if(tab==7 && view!=null){live();return;}
        box(0,0,width,height,0x39070604);
        g.pose().pushMatrix();g.pose().translate(ox,oy);g.pose().scale(scale,scale);
        switch(tab){
            case 2,4->journal();
            case 3->archive();
            case 9->document();
            case 12->audio();
            case 11->reader();
            default->pda();
        }
        g.pose().popMatrix();
    }
    void pda(){
        contour("pda",70,175,498,77,164,506,98,146,526,193,146,526,219,120,552,310,78,594,378,13,659);
        art("pda",175,76,320,18);

        int start=clock%5200<110?2:0;
        box(202,113,265,175,0xff101d1b);
        box(202,113,265,14,0xff96b59b);
        txt("SCP FOUNDATION  //  FIELD PDA   v4.1",207,116,INK);
        txt("−   □   ×",423,116,INK);
        hit(452,112,16,16,this::onClose);
        int mode=value("grid");
        g.pose().pushMatrix();g.pose().translate(start,0);
        txt(mode==2?"▰  LINE POWER": "▲ LOW BATTERY  3%",208,130,mode==2?PH:clock%1200<650?RED:0xffaf6259);
        txt("NET / "+MODES[mode],352,130,mode==3?RED:PH);
        box(203,142,263,1,0xff80a38d);
        switch(tab){
            case 0->{
                txt("СЕКТОР 17    /    "+(mode==0?"ВНЕ СЕТИ":value("floor")==0?"КПП":"B"+value("floor")),210,151,PH);
                txt(mode==2?"Линия активна   "+value("seconds")+" с":mode==3?"ТРЕВОГА   "+value("seconds")+" с":"0x44B   /   СБОЙ СЕТИ",210,165,mode==2?PH:RED);
                txt(ORIGIN[value("origin")]+"   •   "+value("points")+" очк.",210,186,PH);
                txt("Опыт "+value("xp")+" / 100",210,198,PH);
                txt(flag("finding")?"Поиск…":data.contains("labX")?"X "+value("labX")+"    Z "+value("labZ"):"Координаты не заданы",210,212,GOLD);
                schematic(380,153,2,PH);
                btn(209,231,96,flag("travel")?"Аварийный выход":"Поиск объекта",()->send(flag("travel")?32:30));
                btn(309,231,72,"Архив",()->go(3));btn(385,231,73,"Блокнот",()->go(2));
                btn(209,248,96,"Диагностика",()->go(10));btn(309,248,72,"Медицина",()->go(13));btn(385,248,73,"Камеры",()->go(7));
                btn(209,265,96,"Древо навыков",()->go(1));btn(309,265,72,"Станок",()->go(5));btn(385,265,73,"Карта",()->go(4));
            }
            case 5->{
                box(204,144,260,141,0xff050a05);
                txt("ТЕРМИНАЛ   /   РЕЦЕПТЫ",210,148,0xff75ff89);
                for(int i=0;i<7;i++){
                    int k=i,y=160+i*15;
                    g.renderItem(new ItemStack(Sector.item(Research.CRAFT[i])),208,y-1);
                    btn(229,y,228,Research.RECIPES[i],()->send(40+k));
                }
            }
            case 6->{
                txt("SCP-294    /    2 железных самородка",211,158,GOLD);
                for(int i=0;i<4;i++){int k=i;btn(221,177+20*i,207,Anomalies.LIQUIDS[i],()->{send(50+k);onClose();});}
            }
            case 7->monitor();
            case 10->{
                txt("ДИАГНОСТИКА     //    "+(clock%900<520?"_":""),211,151,GOLD);
                for(int i=0;i<4;i++){
                    int y=171+i*17,col=mode==2?PH:clock%1200<660?RED:0xff725952;
                    txt(new String[]{"B1  /  АРХИВ","B2  /  СКЛАД","B3  /  ШЛЮЗ","ВИДЕОСЕТЬ"}[i],211,y,PH);
                    txt(mode==2?"ON":"OFF",307,y,col);
                    box(337,y+4,62,1,col);box(399,175,1,52,col);box(398,y+2,5,5,col);
                }
                txt("ЩИТ",412,196,GOLD);txt("Нарушений: "+value("outages"),211,237,PH);
                btn(211,250,231,mode==2?"Отключить сеть":"У щита B1  /  Вставить батарею",()->send(60));
            }
            case 13->{
                txt("БИОМЕТРИЯ   /   "+(flag("plague")?"ЗАРАЖЕНИЕ":value("fractures")>0?"ПЕРЕЛОМ":"СКАНИРОВАНИЕ"),211,151,PH);
                for(int i=0;i<23;i++)box(212+i*10,167,1,38,0xff1e3e32);
                for(int i=0;i<5;i++)box(212,167+i*9,230,1,0xff1e3e32);
                for(int i=0;i<224;i++){int k=(int)((i+clock/23)%58);box(212+i,185+(k==16?-15:k==17?10:k==13?-4:0),2,2,PH);}
                for(int i=0;i<4;i++)txt(WOUNDS[i]+"   "+value(BODIES[i]),213+(i%2)*110,211+i/2*14,PH);
                btn(213,245,140,"Перевязка",()->send(31));txt("M  /  First Aid",361,249,GOLD);
            }
            case 14->{
                btn(307,268,146,"Открыть ящик",()->{onClose();send(61);});
                txt("ХРАНИЛИЩЕ   /   КАРТОТЕКА",210,150,GOLD);
                for(int i=0;i<11;i++){int k=i;btn(210+i%2*124,165+i/2*16,121,"A-"+(i+1)+"  "+(flag("doc"+i)?NOTES[i]:"закрыто"),()->{if(flag("doc"+k))note(k);});}
            }
        }
        if(tab!=0)btn(208,268,82,"‹  Главное",()->go(0));
        g.pose().popMatrix();
        for(int i=0;i<174;i+=2)box(203,113+i,262,1,0x10000000);
        box(204,114+(int)(clock/41%171),260,1,0x3736d087);
        for(int[] path:new int[][]{{341,110,374,148,399,165,418,205,408,243,430,294},{471,151,399,184,396,201,363,255},{374,148,382,171,395,179},{399,165,428,182,463,188}}){
            for(int i=0;i<path.length-2;i+=2)stroke(path[i],path[i+1],path[i+2],path[i+3],0x57cde4e4);
        }
        for(int i=0;i<7;i++)box(450+i,218+i*3,2,1,0x9450796e);
        hit(484,133,19,24,()->go(0));hit(484,158,19,18,()->go(3));hit(484,233,19,21,()->go(7));hit(484,255,19,19,this::onClose);
    }
    void schematic(int x,int y,int k,int col){
        for(int[] r:new int[][]{{12,1,7,30},{1,4,11,7},{19,3,13,9},{2,16,10,10},{19,20,10,9}}){
            int a=x+r[0]*k,b=y+r[1]*k,w=r[2]*k,h=r[3]*k;
            box(a,b,w,1,col);box(a,b,1,h,col);box(a+w,b,1,h,col);box(a,b+h,w,1,col);
        }
        int yy=y+Math.max(1,value("floor"))*8*k;
        box(x+15*k-2,yy-2,5,5,clock%950<580?0xffbe3328:0xffe98a57);
    }
    void journal(){
        contour("journal",48,133,536,55,124,546,224,120,554,263,78,594,333,28,644,378,0,672);
        art("journal",410,40,78,32);
        box(165,82,149,206,0xffeee3c9);box(154,88,11,153,0xffeee3c9);
        for(int i=0;i<17;i++)box(164,96+i*11,151,1,0x29383837);
        box(164,87,1,170,0x65b56e5d);
        String[] p=Manual.HELP[book].split("[|]");
        txt("ДЕНЬ "+(14+book)+"   /   ГРУППА  07",170,85,CARMINE);
        txt(p[0],170,105,INK);
        wrap(p[1],170,122,138,BLUE);
        txt("Сектор 17   ·   "+(book+1)+" / "+Manual.HELP.length,170,238,CARMINE);
        btn(171,257,60,"‹ Назад",()->{book=Math.floorMod(book-1,Manual.HELP.length);sound("page");});
        btn(235,257,62,"Далее ›",()->{book=(book+1)%Manual.HELP.length;sound("page");});
        btn(172,275,124,"Полевой архив",()->go(3));
        if(tab==4){
            box(356,77,165,221,0xffede3ca);
            txt("СХЕМА   /   B"+Math.max(1,value("floor")),370,90,INK);
            schematic(367,110,4,BLUE);
            txt("КПП",379,135,INK);txt("ЛАБ.",453,133,INK);txt("СКЛАД",377,184,INK);
            txt("ШЛЮЗ",449,201,CARMINE);
            stroke(412,174,420,181,CARMINE);stroke(420,174,412,181,CARMINE);
            txt(data.contains("labX")?"X "+value("labX")+"    Z "+value("labZ"):"Нет координат",371,248,BLUE);
            btn(370,267,128,"Найти объект SCP",()->send(30));
        }
        btn(380,303,116,tab==4?"Полевой набросок":"План эвакуации",()->go(tab==4?2:4));
    }
    ArrayList<Integer> rows(){
        var out=new ArrayList<Integer>();
        if(group<=1)for(int i=0;i<Manual.FILES.length;i++)out.add(i);
        if(group!=1)for(int i=0;i<NOTES.length;i++){
            int category=i==4||i==5?2:i==7?4:3;
            if(group==0||group==category)out.add(100+i);
        }
        return out;
    }
    String classification(String id){
        return switch(id){
            case "049","096","077","158","173","176","183","195","268","294","301","3008","3008-2"->"EUCLID";
            case "090","094","233","259","280"->"KETER";
            case "179"->"THAUMIEL";
            default->"SAFE";
        };
    }
    void archive(){
        art("archive",80,47,512,300);art("archive",411,49,103,12);art("archive",455,39,16,12);
        art("archive",68,69,32,260);
        art("archive",593,68,42,19);
        hit(592,65,46,25,this::onClose);
        String[] names={"ВСЕ","SCP","ЛЮДИ","ЛОГИ","ПЛАН"};
        var list=rows();
        for(int i=0;i<5;i++){
            int q=i;int yy=69+i*53;
            boolean over=hit(68,yy,21,49,()->{group=q;offset=0;entry=rows().getFirst();});
            box(69,yy+1,19,46,i==group||over?0xffeddbac:0xffa58f6e);
            g.pose().pushMatrix();g.pose().translate(74,yy+40);g.pose().rotate(-(float)Math.PI/2);
            txt(names[i],0,0,INK);g.pose().popMatrix();
        }
        box(105,103,197,222,0xff201e1b);
        for(int i=0;i<5&&i+offset<list.size();i++){
            int row=list.get(i+offset),y=106+i*40;
            boolean file=row<100;String id=file?Manual.FILES[row].split("[|]")[0]:"";
            boolean found=file?ArchiveCatalog.known(data,id):flag("doc"+(row-100));
            boolean over=hit(107,y,184,38,()->{entry=row;sound("page");});
            box(108,y,184,37,entry==row||over?0xff575044:0xff393631);
            box(108,y,2,37,entry==row?GOLD:0xff776858);
            art("archive",113,111+i*40,24,28);
            txt("FILE   /   "+String.format("%02d",offset+i+1),143,y+4,0xffb9b4a9);
            txt(file?(found?"SCP-"+id:"SCP - ???"):NOTES[row-100],143,y+15,0xfffff7df);
            txt(found?"[ ВОССТАНОВЛЕНО ]":file?"[ ДОПУСК ]":"[ НЕ НАЙДЕНО ]",143,y+25,found?0xffa0cc8c:0xffdd8877);
        }
        box(296,106+offset*163/Math.max(1,list.size()-5),3,34,0xffb6aa90);
        txt("Листы "+(offset+1)+" — "+Math.min(list.size(),offset+5)+"  /  "+list.size(),111,311,0xffd0c6b0);
        box(358,119,204,182,0xffefe7d4);
        for(int i=0;i<5;i++)box(359,120+i*36,199,1,0x106d5b46);
        btn(362,307,137,"Полный каталог SCP",()->SectorMenu.openLiveArchive(this));
        if(entry<100){
            var record=Manual.FILES[entry].split("[|]");
            if(!ArchiveCatalog.known(data,record[0])){
                txt("SCP - ???",363,139,INK);
                txt("ДОСЬЕ ЗАКРЫТО",363,163,CARMINE);
                return;
            }
            txt("ОБЪЕКТ",363,126,INK);
            txt("SCP-"+record[0],363,139,INK);
            txt("КЛАСС",363,162,INK);
            txt(classification(record[0]),363,175,CARMINE);
            if(record[0].equals("167"))art("archive",472,124,90,81);
            else{
                box(472,126,82,64,0xffcdc1a8);box(474,128,78,60,0xff514e47);
                txt("ДОПУСК  3",484,142,0xffece6d0);
                redact(484,162,58,"O5 / 17",3);
            }
            txt("УСЛОВИЯ СОДЕРЖАНИЯ",363,204,INK);
            box(363,216,185,1,0xff857966);
            wrap(record[2],363,224,188,INK);
            btn(365,284,119,"Открыть протокол",()->{doc=0;go(9);});
        }else{
            int i=entry-100;
            txt(NOTES[i],366,137,CARMINE);
            if(flag("doc"+i)){
                wrap(LOGS[i],366,165,181,BLUE);
                btn(365,282,144,"Открыть оригинал",()->note(i));
            }else wrap("Оригинал отсутствует. Ищите документы в контейнерах на площадках Ultimate.",366,176,176,INK);
        }
        box(469,305,100,21,0xffe6dac1);
        for(int i=0;i<2;i++){
            int d=i==0?-1:1;
            btn(471+i*48,308,46,i==0?"‹ Пред.":"След. ›",()->{
                int q=Math.floorMod(list.indexOf(entry)+d,list.size());
                entry=list.get(q);offset=Math.clamp(q-2,0,Math.max(0,list.size()-5));sound("page");
            });
        }
        hit(99,60,211,38,()->go(0));
    }
    void redact(int x,int y,int w,String secret,int level){
        if(mx>=x&&mx<x+w&&my>=y&&my<y+11&&value("access")>=level){
            box(x,y,w,11,0xffeadbb5);txt(secret,x+2,y+2,CARMINE);
        }else{
            box(x,y,w,11,0xff191715);box(x+1,y-1,w-5,1,0xff4a433a);
        }
    }
    void document(){
        if(doc==6||doc==5){
            int x=doc==6?260:202,w=doc==6?152:268;
            box(x+5,118,w,148,0x81000000);box(x,112,w,148,doc==6?0xffe7d483:0xffc7b297);
            box(x,112,w,17,0x384a3424);
            if(doc==5){box(214,141,67,86,INK);box(236,156,22,26,0xffa5a097);box(223,185,47,34,0xffa5a097);}
            txt(NOTES[doc],x+12,116,CARMINE);wrap(LOGS[doc],doc==6?276:290,149,doc==6?116:165,BLUE);
            btn(x+12,237,85,"В архив",()->go(3));return;
        }
        if(doc==9){box(205,37,246,306,0xffb8ad96);box(216,42,248,309,0xffe1ceb0);}
        contour("paper",32,230,450,40,214,458,119,216,455,138,220,449,153,214,457,209,215,450,270,218,456,321,221,455,346,245,432);
        contour("paper",300,220,454,316,201,469,345,172,504,378,138,539);
        int color=doc==2?0xffc0bfa5:doc==3?0xffbca589:doc==7?0xff203951:0xffefe6d2;
        int ink=doc==7?PH:INK;
        box(235,129,199,196,color);
        box(250,102,173,13,0xffefe6d2);
        txt("INCIDENT REPORT  //  SITE-17",254,104,INK);
        if(doc!=7){
            var dust=new java.util.Random(17);
            for(int i=0;i<500;i++)box(236+dust.nextInt(193),131+dust.nextInt(190),dust.nextInt(4)+1,1,0x0c806537);
            box(237,192,194,1,0x239c8055);
            box(237,193,194,1,0x55ffffee);
        }
        if(doc==4)for(int i=0;i<11;i++){box(235,130+i*16,196,8,0x302a9d57);box(236,132+i*16,3,3,INK);box(426,132+i*16,3,3,INK);}
        if(doc==8){for(int i=1;i<3;i++)box(235+i*64,129,2,186,0x34594337);box(235,223,196,2,0x34594337);}
        if(doc==3||doc==2||doc==1){
            var random=new java.util.Random(doc);
            for(int i=0;i<98;i++)box(i%2==0?228+random.nextInt(10):429+random.nextInt(9),129+random.nextInt(184),random.nextInt(7)+1,random.nextInt(13)+1,doc==3?0x98522312:doc==2?0x75435023:0x795b4928);
        }
        int index=entry>=0&&entry<Manual.FILES.length?entry:2;
        String[] file=Manual.FILES[index].split("[|]");
        txt(doc==0?"SCP-"+file[0]+"   /   "+classification(file[0]):NOTES[doc],242,140,ink);
        txt("ДОПУСК  2",242,156,ink);redact(304,155,102,"ОПЕРАЦИЯ  «ИНЕЙ»",2);
        box(242,176,181,1,0xff897657);
        if(doc==7)schematic(272,181,3,PH);
        else wrap(doc==0?file[2]:doc==9&&leaf>0?LOGS[leaf]:LOGS[doc],242,186,180,doc==1?BLUE:ink);
        txt(doc==3?"ЭВАКУАЦИЯ":doc==7?"ВЫ ЗДЕСЬ":"02:40   /   Смена Б",246,260,doc==7?PH:CARMINE);
        btn(243,291,80,"‹ Архив",()->go(3));
        if(doc==0){
            txt("Копия  17-Б",349,293,CARMINE);
            box(346,289,72,1,CARMINE);box(346,305,72,1,CARMINE);
            box(346,289,1,16,CARMINE);box(418,289,1,17,CARMINE);
        }
        if(doc==9||doc==8)btn(346,291,77,"Далее ›",()->{if(doc==8)go(2);else{leaf=(leaf+1)%6;sound("page");}});
        hit(416,314,40,32,()->{if(doc==9){leaf=(leaf+1)%6;sound("page");}else go(3);});
    }
    void live(){
        int h=Math.min(height-50,(width-36)*9/16),w=h*16/9,x=(width-w)/2,y=(height-h)/2;
        box(0,0,width,y,0xff121311);box(0,y+h,width,height-y-h,0xff121311);
        box(0,y,x,h,0xff121311);box(x+w,y,width-x-w,h,0xff121311);
        box(x,y,w,h,0x30214a30);
        for(int i=0;i<h;i+=3)box(x,y+i,w,1,0x31050909);
        txt("CAM-0"+(channel+1)+"  /  SITE 17     Y "+value("camY"+channel),x+6,y+6,0xffeeeeee);
        txt((clock%1200<650?"● REC   ":"        ")+java.time.LocalTime.now().withNano(0),x+w-99,y+6,0xffeeeeee);
        txt("ОБНАРУЖЕНО  "+value("motion"+channel),x+6,y+h-14,PH);
        g.pose().pushMatrix();g.pose().translate(ox,oy);g.pose().scale(scale,scale);
        for(int i=0;i<4;i++){int k=i;btn(159+i*71,342,67,"CAM-0"+(i+1),()->channel=k);}
        btn(448,342,69,"‹ КПК",()->go(0));g.pose().popMatrix();
    }
    void monitor(){
        boolean live=(value("cameraMask")&(1<<channel))!=0;
        box(209,148,250,95,0xff08100d);
        if(!live){
            var random=new java.util.Random(clock/130);
            for(int i=0;i<640;i++)box(209+random.nextInt(241),148+random.nextInt(93),random.nextInt(9)+1,1,0x5384887e);
            txt("NO SIGNAL",310,192,PH);
        }else{
            schematic(367,152,2,PH);
            txt("REC   /   CAM-0"+(channel+1)+"  •  Y "+value("camY"+channel),216,155,RED);
            txt("Движение   "+value("motion"+channel),216,172,PH);
            wrap("Датчик присутствия   /   8 м",216,194,127,PH);
        }
        txt(java.time.LocalTime.now().withNano(0).toString(),407,151,PH);
        for(int i=0;i<4;i++){int k=i;btn(209+62*i,246,59,"CAM-0"+(i+1),()->channel=k);}
        if(flag("film"+channel))btn(305,268,148,"Архив записи",()->{doc=10;go(12);});
    }
    void reader(){
        box(252,60,168,260,0xff151614);box(256,64,160,252,0xff48483d);
        box(264,78,144,61,0xff101711);
        txt("S17   //   УРОВЕНЬ  3",273,87,PH);
        txt(value("grid")!=2?"СЕТЬ ОТКЛЮЧЕНА":value("access")>=3?"КАРТА ПРИНЯТА":"ВВЕДИТЕ КОД",273,104,GOLD);
        txt(code+"_",273,121,PH);
        for(int i=0;i<12;i++){
            int k=i;
            btn(264+49*(i%3),151+(i/3)*27,45,i<9?""+(i+1):i==9?"C":i==10?"0":"OK",()->{
                sound("page");
                if(k==9)code="";
                else if(k==11){if(code.length()==4||value("access")>=3){send(10000+Integer.parseInt(code.isEmpty()?"0":code));onClose();}}
                else if(code.length()<4)code+=k==10?"0":String.valueOf(k+1);
            });
        }
        box(273,268,126,9,0xff10110f);box(278,272,116,1,value("access")>=3?PH:RED);
        btn(270,289,132,"Приложить карту",()->{if(value("access")>=3){send(10000);onClose();}});
    }
    void audio(){
        boolean active=play>0 && clock-play<6000;
        box(200,204,272,123,INK);box(204,208,264,115,0xff5d5c51);
        box(223,222,226,61,0xff1a201f);
        for(int x:new int[]{264,404}){
            double t=active?clock*.005:0;
            for(int i=0;i<8;i++){double a=t+i*Math.PI/4;box(x+(int)(15*Math.cos(a)),249+(int)(15*Math.sin(a)),5,5,0xffcac1aa);}
        }
        txt("C-60   /   17",302,247,PH);
        if(active){
            box(218,289,(int)((clock-play)*234/6000),2,PH);
            box(187,157,300,37,0xcc080904);wrap(LOGS[10],201,166,272,PH);
        }
        btn(221,298,92,active?"STOP":"PLAY",()->{
            if(active){minecraft.getSoundManager().stop(Sector.id("drip"),net.minecraft.sounds.SoundSource.MASTER);play=0;}
            else{play=clock;sound("drip");sound("relay");}
        });
        btn(348,298,102,"Назад",()->go(3));
    }
}

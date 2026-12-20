package dev.sector17;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.util.ArrayList;
import java.util.List;

final class SectorMenu extends Screen {
    private static final String FEEDBACK = "https://github.com/wished2die/Sector-17/issues/new";
    private static final int PAPER = 0xffe6e5dc;
    private static final int MUTED = 0xffb7c1c6;
    private static final int AMBER = 0xffd0a363;
    private enum Page { HOME, PLAY, ARCHIVE, FILE }
    private final Page page;
    private final Screen previous;
    private List<MenuArchive.Source> sources = List.of();
    private int sourceIndex;
    private int first;
    private ArchiveCatalog.File file;
    private int textOffset;
    private boolean live;

    SectorMenu() { this(Page.HOME,null); }

    private SectorMenu(Page page,Screen previous) {
        super(Component.literal(switch(page) {
            case HOME -> "SECTOR-17";
            case PLAY -> "Играть";
            case ARCHIVE -> "Архив данных";
            case FILE -> "Досье";
        }));
        this.page = page;
        this.previous = previous;
    }

    static void opening(ScreenEvent.Opening event) {
        if (event.getNewScreen() != null && event.getNewScreen().getClass() == TitleScreen.class) {
            event.setNewScreen(new SectorMenu());
        }
    }

    static void openLiveArchive(Screen previous){
        var screen=new SectorMenu(Page.ARCHIVE,previous);
        screen.live=true;
        Minecraft.getInstance().setScreen(screen);
    }

    @Override public boolean isPauseScreen(){return !live;}

    @Override protected void init() {
        int x = margin();
        int y = top();
        int w = columnWidth();
        switch (page) {
            case HOME -> {
                row("Играть",x,y,w,() -> open(Page.PLAY));
                row("Архив данных",x,y + 22,w,() -> open(Page.ARCHIVE));
                row("Настройки",x,y + 44,w,() -> minecraft.setScreen(new OptionsScreen(this,minecraft.options)));
                addRenderableWidget(new MenuButton(x,y + 66,w,"Feedback",ConfirmLinkScreen.confirmLink(this,FEEDBACK,false)));
                row("Выйти",x,y + 88,w,minecraft::stop);
            }
            case PLAY -> {
                row("Одиночная игра",x,y,w,() -> minecraft.setScreen(new SelectWorldScreen(this)));
                var multiplayer = row("Мультиплеер",x,y + 22,w,() -> minecraft.setScreen(new JoinMultiplayerScreen(this)));
                multiplayer.active = minecraft.allowsMultiplayer();
                row("Назад",x,y + 52,w,this::onClose);
            }
            case ARCHIVE -> initArchive(x,y,w);
            case FILE -> row("Назад",x,height - 25,w,this::onClose);
        }
    }

    private void initArchive(int x,int y,int w) {
        sources = live?List.of(new MenuArchive.Source("live","Текущий мир",MenuArchive.unlocked(FieldClient.data)))
            :MenuArchive.read(minecraft);
        if (!sources.isEmpty()) sourceIndex = Math.floorMod(sourceIndex,sources.size());
        if (sources.size() > 1) {
            row("‹",x,y,21,() -> selectSource(-1));
            row("›",x + w - 21,y,21,() -> selectSource(1));
        }
        var entries = archiveEntries();
        int rows = visibleRows();
        first = Math.clamp(first,0,Math.max(0,entries.size() - rows));
        for (int i = first; i < Math.min(entries.size(),first + rows); i++) {
            var entry = entries.get(i);
            boolean unlocked=isUnlocked(entry);
            String label=unlocked?"SCP-"+entry.id()+(entry.title().isBlank()?"":"  "+entry.title()):"SCP - ???";
            row(label,x,y + 25 + 20 * (i - first),w,() -> {
                if(!unlocked)return;
                var detail = new SectorMenu(Page.FILE,this);
                detail.file = entry;
                detail.live=live;
                minecraft.setScreen(detail);
            }).active=unlocked;
        }
        if (entries.size() > rows) {
            int bottom = height - 25;
            row("‹",x + w - 48,bottom,21,() -> move(-rows)).active = first > 0;
            row("›",x + w - 21,bottom,21,() -> move(rows)).active = first + rows < entries.size();
        }
        row("Назад",x,height - 25,Math.min(w,88),this::onClose);
    }

    private boolean isUnlocked(ArchiveCatalog.File entry){
        return !sources.isEmpty()&&sources.get(sourceIndex).flags().getBooleanOr(entry.id(),false);
    }

    private List<ArchiveCatalog.File> archiveEntries(){
        var entries=new ArrayList<>(ArchiveCatalog.files());
        entries.sort(java.util.Comparator.comparing(entry->!isUnlocked(entry)));
        return entries;
    }

    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        if(page==Page.ARCHIVE&&dy!=0){move(dy>0?-1:1);return true;}
        if(page==Page.FILE&&dy!=0){textOffset=Math.max(0,textOffset+(dy>0?-3:3));return true;}
        return super.mouseScrolled(x,y,dx,dy);
    }

    private int margin() { return Math.max(12,width / 16); }
    private int top() { return Math.max(51,height / 3); }
    private int columnWidth() { return Math.min(page == Page.ARCHIVE ? 252 : 184,width - margin() * 2); }
    private int visibleRows() { return Math.max(1,(height - top() - 55) / 20); }
    private void selectSource(int delta) { sourceIndex += delta; first = 0; rebuildWidgets(); }
    private void move(int delta) { first += delta; rebuildWidgets(); }
    private void open(Page next) { minecraft.setScreen(new SectorMenu(next,this)); }
    private Button row(String label,int x,int y,int w,Runnable action) {
        return addRenderableWidget(new MenuButton(x,y,w,label,button -> action.run()));
    }

    @Override public boolean shouldCloseOnEsc() { return previous != null; }
    @Override public void onClose() { if (previous != null) minecraft.setScreen(previous); }

    @Override public void renderBackground(GuiGraphics g,int mx,int my,float partial) {}

    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        MenuAtmosphere.draw(g,width,height,page == Page.HOME ? 0x3004070b : 0x7804070b);
        int x = margin();
        int titleY = Math.max(10,top() - 38);
        float titleScale = Math.min(3.1f,Math.max(1.7f,(width - 2f*x) / 102));
        g.pose().pushMatrix();
        g.pose().translate(x,titleY);
        g.pose().scale(titleScale,titleScale);
        g.drawString(font,"SECTOR-17",0,0,PAPER,true);
        g.pose().popMatrix();
        g.fill(x,top()-7,x + 44,top()-6,AMBER);
        if (page == Page.ARCHIVE) {
            if (sources.isEmpty()) {
                g.drawString(font,"Досье открываются при изучении объектов",x,top()+6,MUTED,true);
            } else {
                int labelWidth = columnWidth() - (sources.size() > 1 ? 49 : 0);
                g.drawString(font,font.plainSubstrByWidth(sources.get(sourceIndex).label(),labelWidth),
                    x + (sources.size() > 1 ? 25 : 0),top()+6,MUTED,true);
            }
        } else if (page == Page.FILE && file != null) {
            int textWidth = Math.min(width - 2*x - 16,360);
            int y = top();
            g.fill(x-6,y-4,x+textWidth+12,height-30,0xcf101820);
            g.drawString(font,"SCP-" + file.id(),x+3,y+3,AMBER,false);
            var heading = Component.literal(file.title());
            if(!file.title().isBlank())g.drawWordWrap(font,heading,x+3,y+17,textWidth,PAPER);
            int textY=y+22+font.split(heading,textWidth).size()*font.lineHeight;
            var lines=font.split(Component.literal(file.body()),textWidth);
            int visible=Math.max(1,(height-33-textY)/font.lineHeight);
            textOffset=Math.clamp(textOffset,0,Math.max(0,lines.size()-visible));
            for(int i=0;i<visible&&textOffset+i<lines.size();i++)
                g.drawString(font,lines.get(textOffset+i),x+3,textY+i*font.lineHeight,MUTED,false);
        }
        super.render(g,mx,my,partial);
    }

    private static final class MenuButton extends Button {
        MenuButton(int x,int y,int w,String label,OnPress action) {
            super(x,y,w,19,Component.literal(label),action,DEFAULT_NARRATION);
        }

        @Override protected void renderContents(GuiGraphics g,int mx,int my,float partial) {
            var font = Minecraft.getInstance().font;
            int x = getX();
            int y = getY();
            boolean hot = active && isHoveredOrFocused();
            if (hot) {
                g.fill(x,y,x+getWidth(),y+getHeight(),0xe8cfd4ce);
                g.fill(x,y,x+2,y+getHeight(),AMBER);
            } else {
                g.fill(x,y,x+getWidth(),y+getHeight(),0x5910141b);
                g.fill(x,y+getHeight()-1,x+getWidth(),y+getHeight(),0x50677880);
            }
            String label = font.plainSubstrByWidth(getMessage().getString(),getWidth()-12);
            g.drawString(font,label,x+6,y+(getHeight()-font.lineHeight)/2,
                !active ? 0xff8c969b : hot ? 0xff141e24 : PAPER,!hot);
        }
    }
}

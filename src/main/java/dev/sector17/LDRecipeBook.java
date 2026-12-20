package dev.sector17;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.*;

final class LDRecipeBook extends Screen {
    record Result(String id,Integer count){}
    record Page(String[] pattern,Map<String,String> key,String[] ingredients,Result result){}
    static final Page[] BOOK=Lockdown.read("book",Page[].class);
    int row;
    ItemStack hover;
    EditBox search;
    LDRecipeBook(){super(Component.literal("Lockdown"));}
    @Override protected void init(){
        int left=(width-280)/2;
        search=new EditBox(font,3,left<62?height-20:height/2,Math.max(58,left-6),16,Component.literal("Поиск"));
        search.setResponder(value->{
            String needle=value.toLowerCase(Locale.ROOT);
            for(int i=0;i<BOOK.length;i++){
                var item=stack(BOOK[i].result.id);
                if(item.getHoverName().getString().toLowerCase(Locale.ROOT).contains(needle)){
                    row=Math.min(last(),i/2);break;
                }
            }
        });
        addRenderableWidget(search);
    }
    static int last(){return Math.max(0,(BOOK.length+1)/2-2);}
    static ItemStack stack(String name){
        if(name==null)return ItemStack.EMPTY;
        if(name.equals("#minecraft:logs"))return new ItemStack(Items.OAK_LOG);
        if(name.equals("#minecraft:leaves"))return new ItemStack(Items.OAK_LEAVES);
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(name)));
    }
    void icon(GuiGraphics g,ItemStack item,int x,int y,int mx,int my){
        if(item.isEmpty())return;
        g.renderItem(item,x,y);g.renderItemDecorations(font,item,x,y);
        if(mx>=x&&mx<x+16&&my>=y&&my<y+16)hover=item;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        row=Math.clamp(row-(int)Math.signum(dy),0,last());return true;
    }
    @Override public void render(GuiGraphics g,int mx,int my,float t){
        int x=(width-280)/2,y=(height-180)/2;
        hover=ItemStack.EMPTY;
        for(int i=0;i<2;i++)g.blit(RenderPipelines.GUI_TEXTURED,Sector.id("textures/gui/lockdown/recipe_book"+(i+1)+".png"),
            x+i*141,y+i,0,0,i==0?141:140,180,256,256);
        for(int i=0;i<4&&row*2+i<BOOK.length;i++){
            Page page=BOOK[row*2+i];
            int a=x+i%2*134,b=y+i/2*68;
            var output=stack(page.result.id);output.setCount(page.result.count==null?1:page.result.count);
            icon(g,output,a+111,b+49,mx,my);
            for(int slot=0;slot<9;slot++){
                int r=slot/3,c=slot%3;
                String input=null;
                if(page.pattern!=null){
                    if(r<page.pattern.length&&c<page.pattern[r].length())input=page.key.get(page.pattern[r].substring(c,c+1));
                }else if(slot<page.ingredients.length)input=page.ingredients[slot];
                icon(g,stack(input),a+17+c*18,b+31+r*18,mx,my);
            }
        }
        g.drawCenteredString(font,"Используйте колёсико мыши, чтобы листать страницы",width/2,Math.max(0,y-16),0xff8aff84);
        g.drawString(font,"Поиск:",3,search.getY()-13,0xff588bf7);
        super.render(g,mx,my,t);
        if(!hover.isEmpty())g.setTooltipForNextFrame(font,hover,mx,my);
    }
}

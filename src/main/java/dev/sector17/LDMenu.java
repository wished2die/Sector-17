package dev.sector17;

import com.google.gson.JsonObject;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.registries.DeferredRegister;

final class LDMenu extends AbstractContainerMenu {
    static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(Registries.MENU,Sector.ID);
    static final java.util.function.Supplier<MenuType<LDMenu>> PRESS=MENUS.register("ld_press",()->new MenuType<>(
        (id,inv)->new LDMenu(id,inv,null,true),FeatureFlags.DEFAULT_FLAGS));
    static final java.util.function.Supplier<MenuType<LDMenu>> CABINET=MENUS.register("ld_cabinet",()->new MenuType<>(
        (id,inv)->new LDMenu(id,inv,null,false),FeatureFlags.DEFAULT_FLAGS));
    static final JsonObject CLASSES=Lockdown.read("classes",JsonObject.class);
    static final java.util.function.Supplier<MenuType<LDMenu>> DESK=MENUS.register("ld_desk",()->new MenuType<>(
        (id,inv)->new LDMenu(id,inv,null,false,true),FeatureFlags.DEFAULT_FLAGS));
    final LDStation station;
    final boolean press;
    final SimpleContainer storage;
    LDMenu(int id,Inventory inv,LDStation station,boolean press){
        this(id,inv,station,press,station!=null&&station.inventory.getContainerSize()==12);
    }
    LDMenu(int id,Inventory inv,LDStation station,boolean press,boolean desk){
        super((press?PRESS:desk?DESK:CABINET).get(),id);
        this.station=station;this.press=press;
        storage=station==null?new SimpleContainer(press?3:desk?12:18):station.inventory;
        if(press){
            addSlot(new Slot(storage,0,63,18){
                public boolean mayPlace(ItemStack stack){return number(stack)!=null;}
            });
            addSlot(new Slot(storage,1,63,54){
                public boolean mayPlace(ItemStack stack){return stack.is(Lockdown.get("blank_document"));}
            });
            addSlot(new Slot(storage,2,99,36){
                public boolean mayPlace(ItemStack stack){return false;}
            });
        }else if(desk)for(int i=0;i<12;i++)addSlot(new Slot(storage,i,i%6*18+30,i/6*18+3));
        else for(int i=0;i<18;i++)addSlot(new Slot(storage,i,i%9*18+3,i/9*18+3));
        int x=press?8:3,y=press?84:desk?80:60;
        for(int i=0;i<27;i++)addSlot(new Slot(inv,9+i,x+i%9*18,y+i/9*18));
        for(int i=0;i<9;i++)addSlot(new Slot(inv,i,x+i*18,y+58));
    }
    static ItemStack document(String id){
        var out=new ItemStack(Lockdown.get("document_"+CLASSES.get(id).getAsString()));
        CustomData.update(DataComponents.CUSTOM_DATA,out,tag->tag.putString("Number",id));
        out.set(DataComponents.CUSTOM_NAME,Component.literal("SCP-"+id.toUpperCase(java.util.Locale.ROOT)));
        return out;
    }
    static String number(ItemStack stack){
        return stack.getItem() instanceof LockdownItem item?Lockdown.DATA.tokens().get(item.key):null;
    }
    @Override public boolean stillValid(Player p){
        return station==null||!station.isRemoved()&&p.level()==station.getLevel()&&p.distanceToSqr(station.getBlockPos().getCenter())<=64;
    }
    @Override public boolean clickMenuButton(Player p,int action){
        if(!press||station==null||action!=0||!stillValid(p)||!storage.getItem(2).isEmpty())return false;
        String id=number(storage.getItem(0));
        if(id==null||!CLASSES.has(id)||!storage.getItem(1).is(Lockdown.get("blank_document")))return false;
        var out=document(id);
        storage.removeItem(0,1);storage.removeItem(1,1);storage.setItem(2,out);
        broadcastChanges();return true;
    }
    @Override public ItemStack quickMoveStack(Player player,int index){
        var slot=slots.get(index);var stack=slot.getItem();var before=stack.copy();
        int n=storage.getContainerSize();
        if(stack.isEmpty()||!(index<n?moveItemStackTo(stack,n,slots.size(),true):moveItemStackTo(stack,0,n,false)))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.set(ItemStack.EMPTY);else slot.setChanged();
        slot.onTake(player,stack);return before;
    }
}

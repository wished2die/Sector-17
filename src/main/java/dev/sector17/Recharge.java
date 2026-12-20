package dev.sector17;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredRegister;

final class Recharge extends CustomRecipe {
    static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS=DeferredRegister.create(Registries.RECIPE_SERIALIZER,Sector.ID);
    static final java.util.function.Supplier<RecipeSerializer<Recharge>> TYPE=SERIALIZERS.register("ld_recharge",()->new CustomRecipe.Serializer<>(Recharge::new));
    Recharge(CraftingBookCategory category){super(category);}
    @Override public RecipeSerializer<Recharge> getSerializer(){return TYPE.get();}
    @Override public boolean matches(CraftingInput input,Level level){return !assemble(input,level.registryAccess()).isEmpty();}
    @Override public ItemStack assemble(CraftingInput input,HolderLookup.Provider lookup){
        var device=ItemStack.EMPTY;
        int charge=0;
        for(var item:input.items()){
            if(item.isEmpty())continue;
            if(item.is(Lockdown.get("battery")))charge+=4000;
            else if(item.is(Lockdown.get("unusual_battery")))charge+=12000;
            else if(device.isEmpty()&&(item.is(Lockdown.get("flashlight"))||item.is(Lockdown.get("nightvision_goggles"))))device=item.copyWithCount(1);
            else return ItemStack.EMPTY;
        }
        if(!device.isDamaged()||charge==0)return ItemStack.EMPTY;
        device.setDamageValue(Math.max(0,device.getDamageValue()-charge));return device;
    }
}

package dev.sector17;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class SectorJei implements IModPlugin {
    @Override public Identifier getPluginUid() {
        return Sector.id("legacy_items");
    }

    @Override public void onRuntimeAvailable(IJeiRuntime runtime) {
        var stacks = Sector.items.entrySet().stream()
            .filter(entry -> UltimateContent.legacyOnly(entry.getKey()))
            .map(entry -> new ItemStack(entry.getValue().get()))
            .toList();
        runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, stacks);
    }
}

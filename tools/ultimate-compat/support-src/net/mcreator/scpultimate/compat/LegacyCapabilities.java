package net.mcreator.scpultimate.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.EntityCapability;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.common.extensions.ILevelExtension;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.BucketResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemAccessItemHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;

public final class LegacyCapabilities {
    private LegacyCapabilities() {}

    public static ResourceHandler<ItemResource> blockInventory(WorldlyContainer container, Direction direction) {
        return new WorldlyContainerWrapper(container, direction);
    }

    public static ResourceHandler<ItemResource> pdaInventory(ItemStack item, ItemAccess access) {
        return new ItemAccessItemHandler(access, DataComponents.CONTAINER, 0);
    }

    public static ResourceHandler<FluidResource> bucket(ItemStack item, ItemAccess access) {
        return new BucketResourceHandler(access);
    }

    public static Object block(ILevelExtension level, BlockCapability<?, ?> capability, BlockPos pos, Object context) {
        var side = (Direction) context;
        if (capability == Capabilities.Item.BLOCK) {
            var value = level.getCapability(Capabilities.Item.BLOCK, pos, side);
            if (value == null) return null;
            // Legacy SCP block procedures use IItemHandlerModifiable to set specific slots.
            if (level instanceof BlockGetter getter &&
                getter.getBlockEntity(pos) instanceof WorldlyContainer contents &&
                contents.getClass().getPackageName().equals("net.mcreator.scpultimate.block.entity")) {
                return new SidedInvWrapper(contents, side);
            }
            return IItemHandler.of(value);
        }
        if (capability == Capabilities.Fluid.BLOCK) {
            var value = level.getCapability(Capabilities.Fluid.BLOCK, pos, side);
            return value == null ? null : IFluidHandler.of(value);
        }
        if (capability == Capabilities.Energy.BLOCK) {
            var value = level.getCapability(Capabilities.Energy.BLOCK, pos, side);
            return value == null ? null : IEnergyStorage.of(value);
        }
        throw new IllegalArgumentException("Unmapped Ultimate block capability " + capability);
    }

    public static Object item(ItemStack stack, ItemCapability<?, ?> capability) {
        var access = ItemAccess.forStack(stack);
        if (capability == Capabilities.Item.ITEM) {
            var value = access.getCapability(Capabilities.Item.ITEM);
            return value == null ? null : IItemHandler.of(value);
        }
        if (capability == Capabilities.Fluid.ITEM) {
            var value = access.getCapability(Capabilities.Fluid.ITEM);
            return value == null ? null : IFluidHandler.of(value);
        }
        throw new IllegalArgumentException("Unmapped Ultimate item capability " + capability);
    }

    public static Object entity(Entity entity, EntityCapability<?, ?> capability) {
        if (capability == Capabilities.Item.ENTITY) {
            var value = entity.getCapability(Capabilities.Item.ENTITY);
            return value == null ? null : IItemHandler.of(value);
        }
        throw new IllegalArgumentException("Unmapped Ultimate entity capability " + capability);
    }
}

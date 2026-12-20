package dev.sector17;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

final class LockdownRooms {
    static final ResourceKey<Level> POCKET = ResourceKey.create(Registries.DIMENSION, Sector.id("pocket"));

    static boolean build(ServerPlayer player, BlockPos pos, String number, boolean oriented, boolean preview) {
        Profile.tip(player, "Камеры Lockdown доступны в существующих постройках");
        return false;
    }
}

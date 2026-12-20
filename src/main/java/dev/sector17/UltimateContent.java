package dev.sector17;

import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

final class UltimateContent {
    static final String MOD_ID = "scp_ultimate";
    static final Set<String> RECOVERABLE_EXHIBITS = Set.of(
        "scp_077", "scp_090", "scp_141", "scp_155", "scp_158", "scp_159", "scp_176", "scp_183",
        "scp_212", "scp_216", "scp_233", "scp_243", "scp_259", "scp_301", "scp_343"
    );
    private static final Set<String> LEGACY_ONLY = Set.of(
        "card2", "card3", "scp_063", "scp_094", "scp_179", "scp_195",
        "scp_261", "scp_268", "scp_287", "scp_294"
    );

    static boolean legacyOnly(String key) {
        if (key.endsWith("_spawn_egg")) return false;
        return key.startsWith("ld_") || LEGACY_ONLY.contains(key);
    }

    static boolean isUltimate(EntityType<?> type) {
        return MOD_ID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace());
    }

    static int clearance(ServerPlayer player) {
        if (Research.has(player,Sector.item("card3"),1)) return 3;
        for (String card : new String[]{"level_3_keycard", "level_4_keycard", "level_5_keycard", "omni_keycard"}) {
            var item = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MOD_ID,card));
            if (Research.has(player,item,1)) return 3;
        }
        var card = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(MOD_ID,"level_2_keycard"));
        return Research.has(player,card,1) || Research.has(player,Sector.item("card2"),1) ? 2 : 0;
    }
}

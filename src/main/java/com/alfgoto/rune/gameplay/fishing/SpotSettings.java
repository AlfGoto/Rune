package com.alfgoto.rune.gameplay.fishing;

import org.bukkit.configuration.ConfigurationSection;

/** The {@code fishing.spots} numbers (config/fishing.yml). Distances are in blocks. */
record SpotSettings(
        int perArea,
        double nearRadius,
        int minDistance,
        int maxDistance,
        int searchUp,
        int searchDown,
        int tries,
        int minLifetimeSeconds,
        int maxLifetimeSeconds,
        int gapSeconds,
        int restSeconds,
        int unseenSeconds) {

    static SpotSettings load(ConfigurationSection config) {
        return new SpotSettings(
                config.getInt("fishing.spots.per-area"),
                config.getDouble("fishing.spots.near-radius"),
                config.getInt("fishing.spots.min-distance"),
                config.getInt("fishing.spots.max-distance"),
                config.getInt("fishing.spots.search-up"),
                config.getInt("fishing.spots.search-down"),
                config.getInt("fishing.spots.tries"),
                config.getInt("fishing.spots.min-lifetime-seconds"),
                config.getInt("fishing.spots.max-lifetime-seconds"),
                config.getInt("fishing.spots.gap-seconds"),
                config.getInt("fishing.spots.rest-seconds"),
                config.getInt("fishing.spots.unseen-seconds"));
    }
}

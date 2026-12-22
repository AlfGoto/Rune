package com.alfgoto.rune.gameplay.fishing;

import org.bukkit.configuration.ConfigurationSection;

/**
 * The {@code fishing.lava} numbers (config/lava_fishing.yml). Heights are in blocks above the bottom of the surface lava
 * block, times in ticks.
 */
record LavaSettings(
        double floatHeight,
        double biteDip,
        int biteMinTicks,
        int biteMaxTicks,
        int itemRescueTicks,
        int catchXpMin,
        int catchXpMax) {

    static LavaSettings load(ConfigurationSection config) {
        return new LavaSettings(
                config.getDouble("fishing.lava.float-height"),
                config.getDouble("fishing.lava.bite-dip"),
                config.getInt("fishing.lava.bite-min-ticks"),
                config.getInt("fishing.lava.bite-max-ticks"),
                config.getInt("fishing.lava.item-rescue-ticks"),
                config.getInt("fishing.lava.catch-xp-min"),
                config.getInt("fishing.lava.catch-xp-max"));
    }
}

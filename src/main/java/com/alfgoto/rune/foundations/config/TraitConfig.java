package com.alfgoto.rune.foundations.config;

import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Balancing numbers of the Copper and Momentum Traits, read from {@code tools.copper} and
 * {@code tools.momentum} in config.yml. A bad value logs a clear error and falls back to the bundled value.
 *
 * @param copperBlocksPerStage blocks broken for one oxidation stage (4 stages, so 3 steps)
 * @param copperSpeed efficiency in % at the last stage (the Trait value, scaled by stage / 3)
 * @param momentumSpeed efficiency in % at full Momentum (the Trait value, scaled by blocks in a row / max)
 * @param momentumMaxBlocks blocks in a row at full Momentum
 * @param momentumResetSeconds seconds between two breaks that reset Momentum
 * @param momentumCapacityModifier Capacity added to the Redstone Pickaxe, Breeze Axe and Sirocco Shovel
 *     (negative: a drawback)
 */
public record TraitConfig(
        int copperBlocksPerStage,
        double copperSpeed,
        double momentumSpeed,
        int momentumMaxBlocks,
        double momentumResetSeconds,
        int momentumCapacityModifier) {

    public static final String COPPER_BLOCKS_PER_STAGE = "tools.copper.blocks-per-stage";
    public static final String COPPER_SPEED = "tools.copper.speed";
    public static final String MOMENTUM_SPEED = "tools.momentum.speed";
    public static final String MOMENTUM_MAX_BLOCKS = "tools.momentum.max-blocks";
    public static final String MOMENTUM_RESET_SECONDS = "tools.momentum.reset-seconds";
    public static final String MOMENTUM_CAPACITY_MODIFIER = "tools.momentum.capacity-modifier";

    /** The bundled values. */
    public static TraitConfig defaults() {
        return RuneConfig.defaults().traits();
    }

    public static TraitConfig load(ConfigurationSection section, Logger logger) {
        return new TraitConfig(
                ConfigNumbers.whole(section, logger, COPPER_BLOCKS_PER_STAGE, 1_000_000),
                ConfigNumbers.positive(section, logger, COPPER_SPEED),
                ConfigNumbers.positive(section, logger, MOMENTUM_SPEED),
                ConfigNumbers.whole(section, logger, MOMENTUM_MAX_BLOCKS, 1_000_000),
                ConfigNumbers.positive(section, logger, MOMENTUM_RESET_SECONDS),
                capacity(section, logger, MOMENTUM_CAPACITY_MODIFIER));
    }

    private static int capacity(ConfigurationSection s, Logger log, String path) {
        int fallback = (int) BundledConfig.number(path);
        if (!s.contains(path, true)) {
            log.severe("Config '" + path + "' is missing. Using the bundled value " + fallback + ".");
            return fallback;
        }
        Object raw = s.get(path);
        if (!(raw instanceof Number n) || n.doubleValue() != Math.rint(n.doubleValue())
                || Math.abs(n.doubleValue()) > 1000) {
            log.severe("Config '" + path + "' must be a whole number from -1000 to 1000, got '" + raw
                    + "'. Using the bundled value " + fallback + ".");
            return fallback;
        }
        return n.intValue();
    }
}

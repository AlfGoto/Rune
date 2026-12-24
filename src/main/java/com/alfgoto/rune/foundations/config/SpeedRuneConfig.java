package com.alfgoto.rune.foundations.config;

import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Balancing numbers of the mining speed Runes, read from the {@code runes.speed} section of config.yml:
 * the speed per Rank (in %) and the Max Rank of Efficiency (docs/jobs/mining.md).
 * A bad value logs a clear error and falls back to the bundled value.
 */
public record SpeedRuneConfig(
        double efficiencyPerRank,
        int efficiencyMaxRank) {

    public static final String EFFICIENCY = "runes.speed.efficiency";

    /** The bundled values. */
    public static SpeedRuneConfig defaults() {
        return RuneConfig.defaults().speedRunes();
    }

    /** Reads the {@code runes.speed} section. Bad or missing values are logged and replaced by the bundled values. */
    public static SpeedRuneConfig load(ConfigurationSection section, Logger logger) {
        return new SpeedRuneConfig(
                ConfigNumbers.positive(section, logger, EFFICIENCY + ".per-rank"),
                ConfigNumbers.whole(section, logger, EFFICIENCY + ".max-rank", 1000));
    }
}

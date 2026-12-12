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
                number(section, logger, EFFICIENCY + ".per-rank"),
                (int) whole(section, logger, EFFICIENCY + ".max-rank"));
    }

    private static double number(ConfigurationSection s, Logger log, String path) {
        double fallback = BundledConfig.number(path);
        if (!s.contains(path, true)) {
            log.severe("Config '" + path + "' is missing. Using the bundled value " + fallback + ".");
            return fallback;
        }
        Object raw = s.get(path);
        if (!(raw instanceof Number n) || !Double.isFinite(n.doubleValue()) || n.doubleValue() <= 0) {
            log.severe("Config '" + path + "' must be a number greater than 0, got '" + raw + "'. Using the bundled value "
                    + fallback + ".");
            return fallback;
        }
        return n.doubleValue();
    }

    private static double whole(ConfigurationSection s, Logger log, String path) {
        double fallback = BundledConfig.number(path);
        double value = number(s, log, path);
        if (value != Math.rint(value) || value > 1000) {
            log.severe("Config '" + path + "' must be a whole number from 1 to 1000, got '" + value
                    + "'. Using the bundled value " + fallback + ".");
            return fallback;
        }
        return value;
    }
}

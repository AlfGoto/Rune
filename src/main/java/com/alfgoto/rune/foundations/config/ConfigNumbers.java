package com.alfgoto.rune.foundations.config;

import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Reads one number of config.yml for the config classes. A missing or bad value logs a clear error and gives the
 * bundled value ({@link BundledConfig}).
 */
final class ConfigNumbers {

    private ConfigNumbers() {}

    /** A number greater than 0. */
    static double positive(ConfigurationSection s, Logger log, String path) {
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

    /** A whole number from 1 to {@code max}. */
    static int whole(ConfigurationSection s, Logger log, String path, int max) {
        double value = positive(s, log, path);
        if (value != Math.rint(value) || value > max) {
            double fallback = BundledConfig.number(path);
            log.severe("Config '" + path + "' must be a whole number from 1 to " + max + ", got '" + value
                    + "'. Using the bundled value " + fallback + ".");
            return (int) fallback;
        }
        return (int) value;
    }
}

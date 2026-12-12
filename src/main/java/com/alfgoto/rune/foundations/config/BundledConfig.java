package com.alfgoto.rune.foundations.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The {@code config.yml} bundled in the plugin jar (built from {@code src/main/resources/config/*.yml}): the only
 * place a default value lives. When a server owner's file lacks a key or holds a bad value, the config classes log
 * an error and use the bundled value from here. Nothing repeats a default in code.
 */
public final class BundledConfig {

    /**
     * Logger for reading the bundled file itself: a problem there is a bug in the plugin, so it throws instead
     * of logging.
     */
    static final Logger STRICT = new Logger("Rune", null) {
        @Override
        public void log(LogRecord record) {
            if (record.getLevel().intValue() >= Level.SEVERE.intValue()) {
                throw new IllegalStateException("Bundled config.yml: " + record.getMessage());
            }
        }
    };

    private static ConfigurationSection bundled;

    private BundledConfig() {}

    /** The bundled config.yml, read once. Treat it as read-only. */
    public static synchronized ConfigurationSection section() {
        if (bundled == null) {
            try (InputStream in = BundledConfig.class.getResourceAsStream("/config.yml")) {
                if (in == null) {
                    throw new IllegalStateException("config.yml is missing from the plugin jar");
                }
                YamlConfiguration yaml = new YamlConfiguration();
                yaml.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                bundled = yaml;
            } catch (IOException | InvalidConfigurationException e) {
                throw new IllegalStateException("The bundled config.yml cannot be read", e);
            }
        }
        return bundled;
    }

    /** A number of the bundled file. Throws when the key is missing: that is a bug of the plugin. */
    public static double number(String path) {
        if (section().get(path) instanceof Number n) {
            return n.doubleValue();
        }
        throw new IllegalStateException("Bundled config.yml has no number at '" + path + "'");
    }

    /** A list of numbers of the bundled file. */
    public static List<Double> numbers(String path) {
        List<?> raw = section().getList(path);
        if (raw == null || !raw.stream().allMatch(Number.class::isInstance)) {
            throw new IllegalStateException("Bundled config.yml has no list of numbers at '" + path + "'");
        }
        return raw.stream().map(n -> ((Number) n).doubleValue()).toList();
    }

    /** A text of the bundled file. */
    public static String string(String path) {
        String value = section().getString(path);
        if (value == null) {
            throw new IllegalStateException("Bundled config.yml has no text at '" + path + "'");
        }
        return value;
    }
}

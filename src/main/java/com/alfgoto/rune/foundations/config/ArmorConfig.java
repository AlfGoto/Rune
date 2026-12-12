package com.alfgoto.rune.foundations.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Balancing numbers of Rune Armor, read from the {@code armor} section of config.yml: protection
 * and durability by piece and Rarity (Common is leather, Uncommon chainmail, Rare iron, Epic diamond,
 * Legendary netherite), and toughness by Rarity. Slots and Capacity are the
 * ones of {@code tools} (same table for Rune Tools and Rune Armor).
 * A bad value logs a clear error and falls back to the default.
 *
 * <p>Pieces are keyed by lower case name: {@code helmet}, {@code chestplate}, {@code leggings}, {@code boots}.
 */
public record ArmorConfig(
        Map<String, List<Integer>> defenseByRarity,
        Map<String, List<Integer>> durabilityByRarity,
        List<Double> toughnessByRarity) {

    public static final String DEFENSE = "armor.defense";
    public static final String DURABILITY = "armor.durability";
    public static final String TOUGHNESS = "armor.toughness-by-rarity";

    static final List<String> PIECES = List.of("helmet", "chestplate", "leggings", "boots");
    static final int RARITY_COUNT = 5;

    public ArmorConfig {
        defenseByRarity = Map.copyOf(defenseByRarity);
        durabilityByRarity = Map.copyOf(durabilityByRarity);
        toughnessByRarity = List.copyOf(toughnessByRarity);
    }

    /** The bundled values. */
    public static ArmorConfig defaults() {
        return RuneConfig.defaults().armor();
    }

    /** Reads the {@code armor} section. Bad or missing values are logged and replaced by the bundled values. */
    public static ArmorConfig load(ConfigurationSection section, Logger logger) {
        return new ArmorConfig(
                readPieces(section, logger, DEFENSE),
                readPieces(section, logger, DURABILITY),
                readList(section, logger, TOUGHNESS));
    }

    private static Map<String, List<Integer>> readPieces(
            ConfigurationSection s, Logger log, String path) {
        Map<String, List<Integer>> out = new LinkedHashMap<>();
        for (String piece : PIECES) {
            String key = path + "." + piece;
            List<Double> values = readList(s, log, key);
            out.put(piece, values.stream().map(v -> (int) Math.rint(v)).toList());
        }
        return out;
    }

    /** Zero is allowed (no toughness). */
    private static List<Double> readList(ConfigurationSection s, Logger log, String path) {
        List<Double> fallback = BundledConfig.numbers(path);
        if (!s.contains(path, true)) {
            log.severe("Config '" + path + "' is missing. Using the bundled value " + fallback + ".");
            return fallback;
        }
        List<?> raw = s.getList(path);
        if (raw == null || raw.size() != RARITY_COUNT) {
            log.severe("Config '" + path + "' must be a list of " + RARITY_COUNT + " numbers, got '" + s.get(path)
                    + "'. Using the bundled value " + fallback + ".");
            return fallback;
        }
        boolean whole = path.startsWith(DEFENSE) || path.startsWith(DURABILITY);
        List<Double> out = new java.util.ArrayList<>();
        for (Object item : raw) {
            if (!(item instanceof Number n)
                    || !Double.isFinite(n.doubleValue())
                    || n.doubleValue() < 0
                    || (whole && n.doubleValue() != Math.rint(n.doubleValue()))
                    || (path.startsWith(DURABILITY) && n.doubleValue() < 1)) {
                log.severe("Config '" + path + "' must only hold " + (whole ? "whole " : "") + "numbers from "
                        + (path.startsWith(DURABILITY) ? "1" : "0") + " up" + ", got '" + item
                        + "'. Using the bundled value " + fallback + ".");
                return fallback;
            }
            out.add(n.doubleValue());
        }
        return out;
    }
}

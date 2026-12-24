package com.alfgoto.rune.foundations.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Structure loot, read from the {@code structure-loot} list of config.yml (docs/design-decisions.md, Relics):
 * one entry per item injected into the chests of one loot table, with its odds and its Job Level gate.
 * Items and Jobs are kept as ids (Foundations does not know them). A bad entry logs an error and is skipped.
 *
 * <p>The {@code cache-loot} list is the same without a Job Level: Caches any player can find
 * (docs/cursed-runes/sources.md). Its entries come after the {@code structure-loot} ones.
 *
 * @param entries one entry per injected item
 */
public record StructureLootConfig(List<Entry> entries) {

    public static final String PATH = "structure-loot";

    public static final String CACHE_PATH = "cache-loot";

    /**
     * One injected item.
     *
     * @param table loot table key, e.g. {@code minecraft:chests/ancient_city}
     * @param blueprint true when {@code id} is a Blueprint id, false when it is a Rune item id
     * @param id the Rune item or Blueprint id
     * @param chance chance per generated chest, from 0 to 1
     * @param job the Job whose level gates it, or empty for no gate
     * @param minLevel the Job Level the player needs (0 with no gate)
     * @param structure the structure key the chest must be in (e.g. {@code abandoned_camp_pale_garden}), or empty
     *     for any chest of the table
     */
    public record Entry(
            String table, boolean blueprint, String id, double chance, String job, int minLevel, String structure) {

        public Entry(String table, boolean blueprint, String id, double chance, String job, int minLevel) {
            this(table, blueprint, id, chance, job, minLevel, "");
        }

        /** Whether the player needs a Job Level to get it. */
        public boolean gated() {
            return !job.isEmpty();
        }
    }

    public StructureLootConfig {
        entries = List.copyOf(entries);
    }

    /** The bundled values. */
    public static StructureLootConfig defaults() {
        return RuneConfig.defaults().structureLoot();
    }

    /** Reads both lists. A missing list logs an error and uses the bundled list. */
    public static StructureLootConfig load(ConfigurationSection section, Logger logger) {
        List<Entry> out = new ArrayList<>(
                section.contains(PATH, true) ? items(section, logger) : bundled(section, logger, PATH, true));
        out.addAll(
                section.contains(CACHE_PATH, true)
                        ? caches(section, logger)
                        : bundled(section, logger, CACHE_PATH, false));
        return new StructureLootConfig(out);
    }

    private static List<Entry> bundled(ConfigurationSection section, Logger logger, String path, boolean gated) {
        logger.severe("Config '" + path + "' is missing. Using the bundled value.");
        if (section == BundledConfig.section()) {
            return List.of();
        }
        return defaults().entries().stream()
                .filter(entry -> entry.gated() == gated)
                .toList();
    }

    private static List<Entry> caches(ConfigurationSection section, Logger logger) {
        List<Entry> out = new ArrayList<>();
        int index = 0;
        for (var raw : section.getMapList(CACHE_PATH)) {
            index++;
            String table = text(raw.get("table"));
            String item = text(raw.get("item"));
            Double chance = number(raw.get("chance"));
            if (table.isEmpty() || item.isEmpty() || chance == null || chance < 0 || chance > 1) {
                logger.severe("Config '" + CACHE_PATH + "' entry " + index
                        + " needs 'table', 'item' and a 'chance' from 0 to 1. Entry skipped.");
                continue;
            }
            out.add(new Entry(tableKey(table), false, item, chance, "", 0, text(raw.get("structure"))));
        }
        return out;
    }

    private static List<Entry> items(ConfigurationSection section, Logger logger) {
        List<Entry> out = new ArrayList<>();
        int index = 0;
        for (var raw : section.getMapList(PATH)) {
            index++;
            String table = text(raw.get("table"));
            String item = text(raw.get("item"));
            String blueprint = text(raw.get("blueprint"));
            String job = text(raw.get("job"));
            Double chance = number(raw.get("chance"));
            Double level = number(raw.get("min-level"));
            boolean oneItem = item.isEmpty() != blueprint.isEmpty();
            if (table.isEmpty()
                    || !oneItem
                    || job.isEmpty()
                    || chance == null
                    || chance < 0
                    || chance > 1
                    || level == null
                    || level < 1) {
                logger.severe("Config '" + PATH + "' entry " + index + " needs 'table', one of 'item' or"
                        + " 'blueprint', 'job', a 'chance' from 0 to 1 and a 'min-level' of 1 or more. Entry skipped.");
                continue;
            }
            boolean isBlueprint = !blueprint.isEmpty();
            out.add(new Entry(
                    tableKey(table),
                    isBlueprint,
                    isBlueprint ? blueprint : item,
                    chance,
                    job,
                    level.intValue(),
                    text(raw.get("structure"))));
        }
        return out;
    }

    private static String tableKey(String table) {
        return table.contains(":") ? table : "minecraft:" + table;
    }

    private static String text(Object raw) {
        return raw == null ? "" : raw.toString().trim().toLowerCase(Locale.ROOT);
    }

    private static Double number(Object raw) {
        return raw instanceof Number number ? number.doubleValue() : null;
    }
}

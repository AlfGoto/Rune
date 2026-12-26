package com.alfgoto.rune.wiki;

import com.alfgoto.rune.foundations.config.StructureLootConfig;
import com.google.auto.service.AutoService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

/**
 * {@code cursed.json}: how long the curse locks, where Cursed Caches are found (chest chances from
 * {@code cache-loot}) and how the Cursed Altar works ({@code cursed-altar}). Everything is read from the config as
 * loaded.
 */
@AutoService(WikiExporter.class)
public final class CursedExporter implements WikiExporter {

    private static final String CURSED_CACHE = "rune_cache_cursed";

    @Override
    public String name() {
        return "cursed";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        ConfigurationSection config = context.rune().plugin().getConfig();
        JsonObject root = new JsonObject();

        JsonObject lock = new JsonObject();
        long ticks = config.getLong("curse-lock.ticks");
        lock.addProperty("ticks", ticks);
        lock.add("minutes", WikiJson.number(ticks / 1200.0));
        lock.add("days", WikiJson.number(ticks / 24000.0));
        root.add("lock", lock);

        JsonArray chests = new JsonArray();
        for (StructureLootConfig.Entry entry :
                context.rune().config().structureLoot().entries()) {
            if (!entry.blueprint() && entry.id().equals(CURSED_CACHE) && !entry.gated()) {
                JsonObject row = new JsonObject();
                row.addProperty("table", entry.table());
                row.add("chancePercent", WikiJson.number(entry.chance() * 100));
                if (!entry.structure().isEmpty()) {
                    row.addProperty("structure", entry.structure());
                }
                chests.add(row);
            }
        }
        root.add("chests", chests);

        ConfigurationSection altar = config.getConfigurationSection("cursed-altar");
        JsonObject json = new JsonObject();
        json.add("nightChancePercent", WikiJson.number(altar.getDouble("night-chance") * 100));
        json.add("minDanger", WikiJson.number(altar.getDouble("min-danger")));
        json.add("healthCostPercent", WikiJson.number(altar.getDouble("health-cost") * 100));
        json.add("healthBonusPercent", WikiJson.number(altar.getDouble("health-bonus") * 100));
        json.add("damageBonusPercent", WikiJson.number(altar.getDouble("damage-bonus") * 100));
        json.add("leaveDistance", WikiJson.number(altar.getDouble("leave-distance")));
        JsonArray waves = new JsonArray();
        if (altar.get("waves") instanceof List<?> list) {
            for (Object wave : list) {
                waves.add(((List<?>) wave).size());
            }
        }
        json.addProperty("waveCount", waves.size());
        json.add("waveSizes", waves);
        root.add("altar", json);

        out.put("cursed.json", root);
    }
}

package com.alfgoto.rune.wiki;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.items.HarvestTier;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.Locale;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/** {@code rarities.json}: the five Rarities, lowest first, and apart from them the Cursed tier. */
@AutoService(WikiExporter.class)
public final class RaritiesExporter implements WikiExporter {

    @Override
    public String name() {
        return "rarities";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        RuneConfig config = context.rune().config();
        JsonArray list = new JsonArray();
        for (Rarity rarity : Rarity.normal()) {
            int index = rarity.ordinal();
            JsonObject json = new JsonObject();
            json.addProperty("id", rarity.id());
            json.addProperty("name", context.text(rarity.translationKey(), rarity.englishName()));
            json.addProperty("colour", hex(rarity.color()));
            json.addProperty("order", index + 1);
            json.addProperty("toolCapacity", config.tools().capacityByRarity().get(index));
            json.addProperty("harvestTier", HarvestTier.defaultFor(rarity).id());
            int armorPoints = 0;
            for (java.util.List<Integer> pieces : config.armor().defenseByRarity().values()) {
                armorPoints += pieces.get(index);
            }
            json.addProperty("armorPoints", armorPoints);
            json.add("questTierMinJobLevel", WikiJson.number(config.questTierMinLevels().get(index)));
            list.add(json);
        }
        JsonObject root = new JsonObject();
        root.add("rarities", list);
        JsonObject cursed = new JsonObject();
        cursed.addProperty("id", Rarity.CURSED.id());
        cursed.addProperty("name", context.text(Rarity.CURSED.translationKey(), Rarity.CURSED.englishName()));
        cursed.addProperty("colour", hex(Rarity.CURSED.color()));
        cursed.add("runeCost", WikiJson.number(config.runeCostCursed()));
        root.add("cursed", cursed);
        out.put("rarities.json", root);
    }

    /** The name colour as shown in game, e.g. {@code #FFAA00} for gold. */
    private static String hex(TextColor color) {
        TextColor resolved = color instanceof NamedTextColor named ? TextColor.color(named.value()) : color;
        return resolved.asHexString().toUpperCase(Locale.ROOT);
    }
}

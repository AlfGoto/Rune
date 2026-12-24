package com.alfgoto.rune.wiki;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/**
 * {@code capacity.json}: Player Capacity by Account Level, the Capacity Cost of a Rune by Rarity and Rank, the tool
 * Capacity and Mastery by Rarity, and the Account XP curve. Read from the loaded config, like the game.
 */
@AutoService(WikiExporter.class)
public final class CapacityExporter implements WikiExporter {

    @Override
    public String name() {
        return "capacity";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        RuneConfig config = context.rune().config();
        ToolMastery mastery = context.rune().get(ToolMastery.class);

        JsonObject player = new JsonObject();
        player.addProperty("base", config.playerCapacityBase());
        player.addProperty("perAccountLevel", config.playerCapacityPerLevel());
        player.addProperty("max", config.playerCapacityMax());

        JsonObject account = new JsonObject();
        account.add("curveBase", WikiJson.number(config.accountCurveBase()));
        account.add("curveExponent", WikiJson.number(config.accountCurveExponent()));

        JsonArray rarities = new JsonArray();
        for (Rarity rarity : Rarity.normal()) {
            int index = rarity.ordinal();
            JsonObject json = new JsonObject();
            json.addProperty("id", rarity.id());
            json.add("runeCostRank1", WikiJson.number(config.runeCostBase().get(index)));
            int toolCapacity = config.tools().capacityByRarity().get(index);
            json.addProperty("toolCapacity", toolCapacity);
            json.addProperty("masteryMaxBonus", mastery.maxBonus(toolCapacity));
            rarities.add(json);
        }

        JsonObject root = new JsonObject();
        root.add("player", player);
        root.add("account", account);
        root.add("rarities", rarities);
        root.add("runeCostPerRank", WikiJson.number(config.runeCostPerRank()));
        root.addProperty("pickaxeMasteryActions", mastery.actionsPerCapacity(ToolKind.PICKAXE));
        root.addProperty("axeMasteryActions", mastery.actionsPerCapacity(ToolKind.AXE));
        root.addProperty("weaponMasteryKills", mastery.actionsPerCapacity(ToolKind.SWORD));
        out.put("capacity.json", root);
    }
}

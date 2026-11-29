package com.alfgoto.rune.wiki;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.Map;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class WikiExportTest {

    private static JsonObject json(Map<String, String> files, String path) {
        assertTrue(files.containsKey(path), "missing " + path);
        return JsonParser.parseString(files.get(path)).getAsJsonObject();
    }

    @Test
    void miningExportHasTheDiamondOreXpFromConfig() throws IOException {
        JsonObject mining = json(WikiExport.render(WikiExport.defaultConfig()), "jobs/mining.json");

        assertEquals("playable", mining.get("status").getAsString());
        assertEquals("Mining", mining.get("name").getAsString());
        assertEquals(30, mining.getAsJsonObject("blockXp").get("diamond_ore").getAsDouble());
        assertEquals(1.0, mining.get("accountRate").getAsDouble());
        assertEquals(100, mining.getAsJsonArray("levels").size());
    }

    @Test
    void changingTheConfigChangesTheJson() throws IOException {
        YamlConfiguration config = WikiExport.defaultConfig();
        config.set("jobs.block-xp.DIAMOND_ORE", 99);

        JsonObject mining = json(WikiExport.render(config), "jobs/mining.json");

        assertEquals(99, mining.getAsJsonObject("blockXp").get("diamond_ore").getAsDouble());
    }

    @Test
    void outputIsStable() throws IOException {
        assertEquals(WikiExport.render(WikiExport.defaultConfig()), WikiExport.render(WikiExport.defaultConfig()));
    }

    @Test
    void plannedJobsOnlyHaveIdAndName() throws IOException {
        JsonObject excavation = json(WikiExport.render(WikiExport.defaultConfig()), "jobs/excavation.json");

        assertEquals("planned", excavation.get("status").getAsString());
        assertEquals("Excavation", excavation.get("name").getAsString());
        assertFalse(excavation.has("blockXp"));
    }

    @Test
    void veinminerHasValuesPerRankFromConfig() throws IOException {
        JsonObject veinminer = json(WikiExport.render(WikiExport.defaultConfig()), "runes/veinminer.json");

        assertEquals("legendary", veinminer.get("rarity").getAsString());
        assertEquals(3, veinminer.get("maxRank").getAsInt());
        JsonArray ranks = veinminer.getAsJsonArray("ranks");
        assertEquals(3, ranks.size());
        assertEquals(8, ranks.get(0).getAsJsonObject().get("value").getAsDouble());
        assertEquals(16, ranks.get(1).getAsJsonObject().get("value").getAsDouble());
        assertEquals(32, ranks.get(2).getAsJsonObject().get("value").getAsDouble());
        assertEquals("pickaxe", veinminer.getAsJsonArray("fits").get(0).getAsString());
    }

    @Test
    void runeDescriptionFollowsTheConfig() throws IOException {
        JsonObject haste = json(WikiExport.render(WikiExport.defaultConfig()), "runes/haste.json");
        assertEquals(
                "Mines 24% faster",
                haste.getAsJsonArray("ranks").get(2).getAsJsonObject().get("description").getAsString());

        YamlConfiguration config = WikiExport.defaultConfig();
        config.set("runes.speed.haste.per-rank", 10);
        haste = json(WikiExport.render(config), "runes/haste.json");
        assertEquals(
                "Mines 30% faster",
                haste.getAsJsonArray("ranks").get(2).getAsJsonObject().get("description").getAsString());
    }

    @Test
    void variantsAreInsideTheirRuneFile() throws IOException {
        Map<String, String> files = WikiExport.render(WikiExport.defaultConfig());
        JsonObject specialist = json(files, "runes/specialist.json");

        assertTrue(specialist.getAsJsonArray("variants").size() >= 8);
        assertEquals("Specialist", specialist.get("name").getAsString());
        assertFalse(files.containsKey("runes/specialist_coal.json"));
        assertFalse(files.containsKey("runes/test_pickaxe.json"));
    }

    @Test
    void raritiesAreInOrderWithCapacityFromConfig() throws IOException {
        JsonArray rarities =
                json(WikiExport.render(WikiExport.defaultConfig()), "rarities.json").getAsJsonArray("rarities");

        assertEquals(5, rarities.size());
        int[] capacity = {3, 6, 10, 14, 18};
        for (int i = 0; i < 5; i++) {
            assertEquals(i + 1, rarities.get(i).getAsJsonObject().get("order").getAsInt());
            assertEquals(capacity[i], rarities.get(i).getAsJsonObject().get("toolCapacity").getAsInt());
        }
        assertEquals("common", rarities.get(0).getAsJsonObject().get("id").getAsString());
        assertEquals("legendary", rarities.get(4).getAsJsonObject().get("id").getAsString());
    }
}

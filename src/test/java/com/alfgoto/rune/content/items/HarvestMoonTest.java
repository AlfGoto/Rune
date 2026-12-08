package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.drops.MagnetListener;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.structureloot.StructureLoot;
import com.alfgoto.rune.gameplay.woodcutting.ReplantRules;
import com.alfgoto.rune.text.Rarity;
import java.util.Random;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Harvest Moon: Legendary hoe Relic, radius 12, replants, pulls drops, found in village chests. */
class HarvestMoonTest {

    private static final String[] VILLAGE_CHESTS = {
        "plains_house", "taiga_house", "savanna_house", "snowy_house", "desert_house", "weaponsmith", "toolsmith",
        "cartographer", "mason", "shepherd", "butcher", "fletcher", "fisher", "tannery", "temple", "armorer"
    };

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void isALegendaryRelicWithRadiusCooldownReplantAndMagnetAndNoRecipe() {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ToolLoadout loadout = plugin.context().get(ToolLoadout.class);
        ItemStack moon = items.create(items.get("harvest_moon"), 1);
        var sources = loadout.sources(moon);
        assertEquals(Rarity.LEGENDARY, items.get("harvest_moon").rarity());
        assertEquals(12, Stacking.total(HarvestMoonModule.EFFECT_ID, sources));
        assertEquals(30, Stacking.total(HarvestMoonModule.COOLDOWN_ID, sources));
        assertEquals(1, Stacking.total(ReplantRules.REPLANT, sources));
        assertTrue(Stacking.total(MagnetListener.ID, sources) > 0);
        assertTrue(plugin.context().get(RecipeBook.class).find("harvest_moon").isEmpty());
    }

    @Test
    void lootIsInEveryVillageChestAndGatedByFarmingLevel25() {
        StructureLoot loot = plugin.context().get(StructureLoot.class);
        // Rigged dice that always roll 0.0: the chance always passes.
        Random alwaysLow = new Random() {
            @Override
            public double nextDouble() {
                return 0.0;
            }
        };
        for (String chest : VILLAGE_CHESTS) {
            String table = "minecraft:chests/village/village_" + chest;
            assertTrue(loot.tables().contains(table), table);
            assertTrue(loot.roll(player.getUniqueId(), table, alwaysLow).isEmpty(), table + " below Farming 25");
        }
        JobRegistry jobs = plugin.context().get(JobRegistry.class);
        plugin.context()
                .get(JobProgress.class)
                .setJobLevel(player.getUniqueId(), jobs.registry().find("farming").orElseThrow(), 25);
        for (String chest : VILLAGE_CHESTS) {
            assertEquals(
                    1,
                    loot.roll(player.getUniqueId(), "minecraft:chests/village/village_" + chest, alwaysLow)
                            .size(),
                    chest);
        }
    }
}

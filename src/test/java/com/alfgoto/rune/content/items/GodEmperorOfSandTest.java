package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.runes.WormFormModule;
import com.alfgoto.rune.foundations.config.StructureLootConfig;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** The God Emperor of Sand Relic: Worm Form at the toggle Rank built in, found in desert pyramid chests. */
class GodEmperorOfSandTest {

    private ServerMock server;
    private ItemRegistry items;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        server.getScheduler().performOneTick();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void isALegendaryShovelWithWormFormAtTheToggleRank() {
        ItemStack relic = items.create(items.get("god_emperor_of_sand"), 1);
        assertEquals(Rarity.LEGENDARY, items.get("god_emperor_of_sand").rarity());
        var sources = loadout.sources(relic, server.addPlayer());
        assertEquals(4, Stacking.total(WormFormModule.RELIC_ID, sources));
    }

    @Test
    void isFoundInDesertPyramidChestsAndLegendaryQuestsAtExcavation25() {
        var config = StructureLootConfig.defaults();
        assertTrue(config.entries().stream().anyMatch(e -> e.id().equals("god_emperor_of_sand")
                && e.table().equals("minecraft:chests/desert_pyramid")
                && e.job().equals("excavation")
                && e.minLevel() == 25));
        assertTrue(config.entries().stream().anyMatch(e -> e.id().equals("god_emperor_of_sand")
                && e.table().equals("rune:quests/excavation")));
    }
}

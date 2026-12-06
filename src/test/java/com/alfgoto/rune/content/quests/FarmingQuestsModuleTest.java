package com.alfgoto.rune.content.quests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class FarmingQuestsModuleTest {

    private RunePlugin plugin;
    private WorldMock world;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("farming");
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Block block(Material type) {
        return block(type, 0);
    }

    private Block block(Material type, int x) {
        Block block = world.getBlockAt(x, 60, 0);
        block.setType(type);
        return block;
    }

    private QuestType type(String id) {
        return plugin.context().get(QuestTypeRegistry.class).registry().get(id);
    }

    @Test
    void theFourTypesRollForFarming() {
        int[] sizes = {64, 40, 5, 100};
        String[] ids = {"farm_collect", "farm_place", "farm_variety", "farm_tool"};
        for (int i = 0; i < ids.length; i++) {
            assertEquals(CoreJobs.FARMING, type(ids[i]).job());
            assertEquals(sizes[i], type(ids[i]).baseSize());
        }
        assertEquals(12, type("farm_variety").maxSize());
    }

    @Test
    void collectCountsCarrotsOnly() {
        var collect = type("farm_collect").objective();
        assertTrue(collect.counts(new JobActionEvent(player, CoreJobs.FARMING, block(Material.CARROTS), null)));
        assertFalse(collect.counts(new JobActionEvent(player, CoreJobs.FARMING, block(Material.WHEAT), null)));
    }

    @Test
    void varietyKeysDifferPerCrop() {
        var wheat = new JobActionEvent(player, CoreJobs.FARMING, block(Material.WHEAT, 0), null);
        var carrots = new JobActionEvent(player, CoreJobs.FARMING, block(Material.CARROTS, 1), null);
        assertNotEquals(FarmingQuestsModule.cropKey(wheat), FarmingQuestsModule.cropKey(carrots));
    }

    @Test
    void toolAndPlaceDoNotCountWithoutTheCopperHoeOrJungle() {
        var event = new JobActionEvent(player, CoreJobs.FARMING, block(Material.CARROTS), null);
        assertFalse(type("farm_tool").objective().counts(event));
        assertFalse(type("farm_place").objective().counts(event));
    }
}

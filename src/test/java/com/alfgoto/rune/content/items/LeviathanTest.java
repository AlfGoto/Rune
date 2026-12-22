package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.generator.BlockPopulator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Leviathan (docs/jobs/fishing/leviathan.md): the rod, and who can fish it up. */
class LeviathanTest {

    private static final int ROLLS = 100_000;

    private ServerMock server;
    private PlayerMock player;
    private RunePlugin plugin;
    private FishingLoot loot;
    private ItemRegistry items;
    private JobProgress progress;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // As in FishingLootTest: the player joins before the plugin loads, in a world that has populators.
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        loot = plugin.context().get(FishingLoot.class);
        items = plugin.context().get(ItemRegistry.class);
        progress = plugin.context().get(JobProgress.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private long leviathans(double luck) {
        Random random = new Random(3);
        long found = 0;
        for (int i = 0; i < ROLLS; i++) {
            var stack = loot.roll(player.getUniqueId(), SpotFamily.OCEAN, luck, random).orElseThrow().icon();
            if (items.of(stack).map(RuneItem::id).filter("leviathan"::equals).isPresent()) {
                found++;
            }
        }
        return found;
    }

    @Test
    void itIsALegendaryFishingRod() {
        RuneItem leviathan = items.get("leviathan");
        assertEquals(Rarity.LEGENDARY, leviathan.rarity());
        assertEquals(ToolKind.FISHING_ROD, items.toolStats(leviathan).orElseThrow().kind());
        assertFalse(leviathan.toolSpec().orElseThrow().particles().isEmpty());
    }

    @Test
    void heldItGivesTheGoldenSpotChance() {
        player.getInventory().setItemInMainHand(items.create(items.get("leviathan"), 1));
        ActiveEffects effects = plugin.context().get(ActiveEffects.class);
        effects.refresh(player);
        assertEquals(15, Stacking.total(LeviathanListener.EFFECT_ID, effects.tool(player)));
    }

    @Test
    void itNeverComesBelowFishingLevel25() {
        progress.setJobLevel(player.getUniqueId(), FishingJobModule.FISHING, 24);
        assertEquals(0, leviathans(0));
    }

    @Test
    void itComesUltraRarelyFromFishingLevel25WhateverTheLuck() {
        progress.setJobLevel(player.getUniqueId(), FishingJobModule.FISHING, 25);
        // 0.05 out of 97.05: about 52 in 100 000 catches.
        long plain = leviathans(0);
        assertTrue(plain > 20 && plain < 100, "found " + plain);
        assertEquals(plain, leviathans(2), 25);
    }
}

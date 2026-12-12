package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.structureloot.StructureLoot;
import com.alfgoto.rune.text.Rarity;
import java.util.Random;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Verdant Heart: Legendary, not craftable, grows crops around the holder, found in jungle temples. */
class VerdantHeartTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private ItemRegistry items;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("verdant");
        items = plugin.context().get(ItemRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        server.getScheduler().performOneTick();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void pulse() {
        VerdantHeartModule.pulse(
                player,
                items,
                plugin.context().get(ActiveEffects.class),
                plugin.context().get(BrokenToolListener.class),
                plugin.context().get(BlockTracker.class),
                plugin.context().get(CustomBlocks.class),
                (int) config("height"),
                (int) config("max_blocks"),
                (int) config("max_height"));
    }

    private double config(String key) {
        return plugin.context().config().traitNumber("verdant_heart", key);
    }

    private Block wheat(int x, int z) {
        Block block = world.getBlockAt(x, 60, z);
        block.setType(Material.WHEAT);
        return block;
    }

    private int age(Block block) {
        return ((Ageable) block.getBlockData()).getAge();
    }

    @Test
    void isALegendaryRelicWithRadiusFiveAndNoRecipe() {
        ItemStack heart = items.create(items.get("verdant_heart"), 1);
        assertEquals(Rarity.LEGENDARY, items.get("verdant_heart").rarity());
        assertEquals(5, Stacking.total(VerdantHeartModule.EFFECT_ID, loadout.sources(heart)));
        assertTrue(plugin.context().get(RecipeBook.class).find("verdant_heart").isEmpty());
    }

    @Test
    void growsCropsWithinTheRadiusOneStageWhileHeld() {
        player.teleport(new Location(world, 0.5, 60, 0.5));
        Block near = wheat(4, 0);
        Block far = wheat(7, 0);
        player.getInventory().setItemInMainHand(items.create(items.get("verdant_heart"), 1));
        pulse();
        assertEquals(1, age(near));
        assertEquals(0, age(far));
        pulse();
        assertEquals(2, age(near));
    }

    @Test
    void doesNothingWhenNotHeld() {
        player.teleport(new Location(world, 0.5, 60, 0.5));
        Block near = wheat(2, 0);
        player.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND_HOE));
        pulse();
        assertEquals(0, age(near));
    }

    @Test
    void lootIsGatedByFarmingLevel25() {
        StructureLoot loot = plugin.context().get(StructureLoot.class);
        assertTrue(loot.tables().contains("minecraft:chests/jungle_temple"));
        assertTrue(loot.roll(player.getUniqueId(), "minecraft:chests/jungle_temple", new Random(1)).isEmpty());
        JobRegistry jobs = plugin.context().get(JobRegistry.class);
        plugin.context()
                .get(JobProgress.class)
                .setJobLevel(player.getUniqueId(), jobs.registry().find("farming").orElseThrow(), 25);
        // Rigged dice that always roll 0.0: a Farming 25 player gets the Heart.
        Random alwaysLow = new Random() {
            @Override
            public double nextDouble() {
                return 0.0;
            }
        };
        assertEquals(
                1,
                loot.roll(player.getUniqueId(), "minecraft:chests/jungle_temple", alwaysLow)
                        .size());
    }
}

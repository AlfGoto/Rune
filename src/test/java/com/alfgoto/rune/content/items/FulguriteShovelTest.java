package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class FulguriteShovelTest {

    private RunePlugin plugin;
    private ServerMock server;
    private ItemRegistry items;
    private RecipeBook book;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick();
        items = plugin.context().get(ItemRegistry.class);
        book = plugin.context().get(RecipeBook.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void craftableAtExcavation13() {
        assertEquals(Rarity.RARE, items.get("fulgurite_shovel").rarity());
        assertEquals(13, book.find("fulgurite_shovel").orElseThrow().level());
        assertEquals("excavation", book.find("fulgurite_shovel").orElseThrow().job().id());
        assertNotNull(server.getRecipe(book.key("fulgurite_shovel")));
    }

    @Test
    void hasCapacityTenAndItsThreeEffects() {
        ItemStack shovel = items.create(items.get("fulgurite_shovel"), 1);
        assertEquals(10, loadout.capacity(shovel));
        assertTrue(loadout.total(shovel, "affinity_desert") > 0);
        assertEquals(1, loadout.total(shovel, FulguriteShovelModule.LIGHTNING_IMMUNITY));
        assertTrue(loadout.total(shovel, FulguriteShovelModule.THUNDER_SPEED) > 0);
    }

    @Test
    void thunderSpeedAppliesOnlyInAThunderstorm() {
        Player player = server.addPlayer();
        Block block = player.getWorld().getBlockAt(0, 64, 0);
        block.setType(Material.SAND);
        ItemStack shovel = items.create(items.get("fulgurite_shovel"), 1);
        SpeedBonuses speed = plugin.context().get(SpeedBonuses.class);
        player.getWorld().setThundering(false);
        double clear = speed.percent(shovel, player, block);
        player.getWorld().setThundering(true);
        assertEquals(30, speed.percent(shovel, player, block) - clear, 0.001);
    }
}

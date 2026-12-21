package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The server has already taken the arrow when the shot event fires: Infinity puts one back. */
class InfinityGiveBackTest {

    private PlayerMock player;

    @BeforeEach
    void setUp() {
        player = MockBukkit.mock().addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void theLastArrowComesBack() {
        InfinityListener.giveBack(player, new ItemStack(Material.ARROW));
        assertTrue(player.getInventory().containsAtLeast(new ItemStack(Material.ARROW), 1));
    }

    @Test
    void onlyOneArrowIsAddedToTheStack() {
        player.getInventory().setItem(9, new ItemStack(Material.ARROW, 63));
        InfinityListener.giveBack(player, new ItemStack(Material.ARROW, 5));
        assertEquals(64, player.getInventory().getItem(9).getAmount());
    }

    @Test
    void anOffhandStackGetsItsArrowBack() {
        player.getInventory().setItemInOffHand(new ItemStack(Material.ARROW, 10));
        InfinityListener.giveBack(player, new ItemStack(Material.ARROW));
        assertEquals(11, player.getInventory().getItemInOffHand().getAmount());
        assertEquals(-1, player.getInventory().first(Material.ARROW));
    }

    @Test
    void aFullInventoryPutsTheLastOffhandArrowBackInTheOffhand() {
        for (int slot = 0; slot < 36; slot++) {
            player.getInventory().setItem(slot, new ItemStack(Material.DIRT, 64));
        }
        InfinityListener.giveBack(player, new ItemStack(Material.ARROW));
        assertEquals(Material.ARROW, player.getInventory().getItemInOffHand().getType());
    }
}

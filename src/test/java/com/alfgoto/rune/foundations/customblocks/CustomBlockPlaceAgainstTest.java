package com.alfgoto.rune.foundations.customblocks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class CustomBlockPlaceAgainstTest {

    private ServerMock server;
    private World world;
    private PlayerMock player;
    private Block tungsten;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("w");
        CustomBlocks blocks = new CustomBlocks("rune");
        CustomBlock solid = blocks.register(CustomBlock.solid("tungsten_ore", 20));
        server.getPluginManager().registerEvents(new CustomBlockListener(blocks), MockBukkit.createMockPlugin());
        player = server.addPlayer();
        player.teleport(new Location(world, 50, 64, 50)); // far from the block: no entity in the way
        tungsten = world.getBlockAt(0, 64, 0);
        blocks.place(tungsten, solid);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PlayerInteractEvent click(ItemStack item, BlockFace face) {
        player.getInventory().setItemInMainHand(item);
        PlayerInteractEvent event = new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, item, tungsten, face,
                EquipmentSlot.HAND);
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void stoneIsPlacedOnTheClickedFace() {
        PlayerInteractEvent event = click(new ItemStack(Material.STONE, 2), BlockFace.EAST);
        assertEquals(Material.STONE, world.getBlockAt(1, 64, 0).getType());
        assertEquals(Event.Result.DENY, event.useItemInHand()); // the vanilla item use must not run too
    }

    @Test
    void aLogLiesAlongTheSideClicked() {
        click(new ItemStack(Material.OAK_LOG), BlockFace.NORTH);
        Block placed = world.getBlockAt(0, 64, -1);
        assertEquals(Material.OAK_LOG, placed.getType());
        assertEquals(org.bukkit.Axis.Z, ((org.bukkit.block.data.Orientable) placed.getBlockData()).getAxis());
    }
}

package com.alfgoto.rune.gameplay.detection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.drops.MagnetListener;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Item;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** The pull puts drops in the inventory with Magnet's loop: no duplication when only part of a drop fits. */
class OrePullDropsTest {

    private World world;
    private Inventory inv;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        world = server.addSimpleWorld("pull");
        inv = server.createInventory(null, 27);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** Fills the inventory with stone, except slot 0: redstone with room for {@code room} more (stone if 0). */
    private void fillLeaving(int room) {
        for (int slot = 0; slot < inv.getSize(); slot++) {
            inv.setItem(slot, new ItemStack(Material.STONE, 64));
        }
        if (room > 0) {
            inv.setItem(0, new ItemStack(Material.REDSTONE, 64 - room));
        }
    }

    private int redstone() {
        int total = 0;
        for (ItemStack stack : inv.getContents()) {
            if (stack != null && stack.getType() == Material.REDSTONE) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    private List<Item> pull(int amount) {
        Item dropped =
                world.dropItem(world.getBlockAt(0, 10, 0).getLocation(), new ItemStack(Material.REDSTONE, amount));
        List<Item> list = new ArrayList<>(List.of(dropped));
        MagnetListener.pull(inv, list.iterator(), true);
        return list;
    }

    @Test
    void aDropThatFitsLeavesTheList() {
        fillLeaving(5);
        assertTrue(pull(5).isEmpty());
        assertEquals(64, redstone());
    }

    @Test
    void aPartlyFittingDropKeepsOnlyTheLeftover() {
        fillLeaving(3);
        List<Item> left = pull(5);
        assertEquals(64, redstone()); // 3 went in
        assertEquals(1, left.size());
        assertEquals(2, left.get(0).getItemStack().getAmount()); // only 2 stay on the ground
    }

    @Test
    void aDropThatDoesNotFitStaysWhole() {
        fillLeaving(0);
        List<Item> left = pull(5);
        assertEquals(0, redstone());
        assertEquals(5, left.get(0).getItemStack().getAmount());
    }
}

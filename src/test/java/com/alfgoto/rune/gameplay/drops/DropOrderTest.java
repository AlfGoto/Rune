package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/**
 * The order of the drop effects with every listener the plugin registers (F3 will replace the event priorities
 * with fixed stages, and this test must stay green): Fortune and Smelt, then Triple, then the route. Chances are
 * multiples of 100, so nothing is random.
 */
class DropOrderTest extends DropTestBase {

    private static int count(Inventory inventory, Material material) {
        int total = 0;
        for (ItemStack stack : inventory.getStorageContents()) {
            if (stack != null && stack.getType() == material) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    /**
     * The Route stage with the Ender Trait: MockBukkit cannot look for items around a block, so the Magnet radius
     * itself is not testable here (it shares the same listener and priority as the Ender pull).
     */
    @Test
    void theRouteStepTakesTheDropsAfterFortuneSmeltAndTriple() {
        hold(
                ToolKind.PICKAXE,
                DropRules.FORTUNE,
                100,
                DropRules.SMELT,
                100,
                TripleOresListener.ID,
                100,
                MagnetListener.ENDER,
                1);
        Block ore = block(Material.IRON_ORE);
        BlockDropItemEvent event = drops(ore, new ItemStack(Material.RAW_IRON, 1));
        server.getPluginManager().callEvent(event);
        // 1 raw iron + 1 Fortune = 2, smelted to ingots, tripled = 6, then sent to the Ender Chest
        assertEquals(6, count(player.getEnderChest(), Material.IRON_INGOT));
        assertEquals(0, count(player.getEnderChest(), Material.RAW_IRON));
        assertEquals(List.of(), result(event));
    }

    @Test
    void withoutMagnetTheChangedDropsStayInTheEvent() {
        hold(ToolKind.PICKAXE, DropRules.FORTUNE, 100, TripleOresListener.ID, 100);
        BlockDropItemEvent event = drops(block(Material.IRON_ORE), new ItemStack(Material.RAW_IRON, 1));
        server.getPluginManager().callEvent(event);
        assertEquals(List.of("RAW_IRON x6"), result(event));
    }

    @Test
    void aPlacedOreGetsNoMultiplierThroughTheRealListeners() {
        hold(ToolKind.PICKAXE, DropRules.FORTUNE, 100, TripleOresListener.ID, 100);
        Block ore = block(Material.IRON_ORE);
        tag(ore, com.alfgoto.rune.foundations.blocktracking.BlockTag.PLACED);
        server.getPluginManager().callEvent(breakEvent(ore));
        BlockDropItemEvent event = drops(ore, new ItemStack(Material.RAW_IRON, 1));
        server.getPluginManager().callEvent(event);
        assertEquals(List.of("RAW_IRON x1"), result(event));
    }
}

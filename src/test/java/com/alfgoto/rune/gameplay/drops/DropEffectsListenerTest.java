package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;

/** Fortune, Smelt (also above 100%) and Silk Touch on real events. */
class DropEffectsListenerTest extends DropTestBase {

    private DropEffectsListener listener(DoubleSupplier random, Predicate<Block> custom) {
        return new DropEffectsListener(items, loadout, new Smelting(), random, custom);
    }

    private List<String> mine(Block block, DoubleSupplier random, ItemStack... vanilla) {
        var listener = listener(random, b -> false);
        triggers.onBlockBreak(breakEvent(block));
        listener.onBreak(breakEvent(block));
        BlockDropItemEvent event = drops(block, vanilla);
        listener.apply(DropContext.of(event, triggers));
        return result(event);
    }

    private static ItemStack raw(int amount) {
        return new ItemStack(Material.RAW_IRON, amount);
    }

    private static ItemStack wheat(int amount) {
        return new ItemStack(Material.WHEAT, amount);
    }

    // --- Fortune ---

    @Test
    void fortuneAddsOneToTheFirstStackPerRoll() {
        hold(ToolKind.PICKAXE, DropRules.FORTUNE, 100);
        assertEquals(
                List.of("RAW_IRON x3", "DIAMOND x1"),
                mine(block(Material.IRON_ORE), UNLUCKY, raw(2), new ItemStack(Material.DIAMOND)));
    }

    @Test
    void fortuneBelowAHundredPercentFollowsTheRoll() {
        hold(ToolKind.PICKAXE, DropRules.FORTUNE, 30);
        assertEquals(List.of("RAW_IRON x2"), mine(block(Material.IRON_ORE), LUCKY, raw(1)));
        assertEquals(List.of("RAW_IRON x1"), mine(block(Material.IRON_ORE), UNLUCKY, raw(1)));
    }

    @Test
    void aFortuneRuneInstalledOnTheToolWorks() {
        ItemStack pick = hold(ToolKind.PICKAXE);
        install(pick, "fortune", 1);
        assertEquals(List.of("RAW_IRON x2"), mine(block(Material.IRON_ORE), LUCKY, raw(1)));
    }

    @Test
    void aToolWithoutRunesChangesNothing() {
        hold(ToolKind.PICKAXE);
        assertEquals(List.of("RAW_IRON x1"), mine(block(Material.IRON_ORE), LUCKY, raw(1)));
    }

    @Test
    void aPlainVanillaToolChangesNothing() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND_PICKAXE));
        assertEquals(List.of("RAW_IRON x1"), mine(block(Material.IRON_ORE), LUCKY, raw(1)));
    }

    // --- Smelt ---

    @Test
    void smeltTurnsTheDropIntoItsFurnaceResult() {
        hold(ToolKind.PICKAXE, DropRules.SMELT, 100);
        assertEquals(List.of("IRON_INGOT x2"), mine(block(Material.IRON_ORE), UNLUCKY, raw(2)));
    }

    @Test
    void smeltBelowAHundredPercentFollowsTheRoll() {
        hold(ToolKind.PICKAXE, DropRules.SMELT, 25);
        assertEquals(List.of("IRON_INGOT x1"), mine(block(Material.IRON_ORE), LUCKY, raw(1)));
        assertEquals(List.of("RAW_IRON x1"), mine(block(Material.IRON_ORE), UNLUCKY, raw(1)));
    }

    @Test
    void smeltAboveAHundredPercentSmeltsAgain() {
        hold(ToolKind.PICKAXE, DropRules.SMELT, 250);
        // cobblestone → stone → smooth stone, then nothing more to smelt
        assertEquals(List.of("SMOOTH_STONE x1"), mine(block(Material.STONE), LUCKY, new ItemStack(Material.COBBLESTONE)));
        // a failed roll still leaves 2 smelts
        assertEquals(
                List.of("SMOOTH_STONE x1"), mine(block(Material.STONE), UNLUCKY, new ItemStack(Material.COBBLESTONE)));
    }

    @Test
    void smeltAHundredAndFiftyPercentGivesTheSecondSmeltOnlyOnARoll() {
        hold(ToolKind.PICKAXE, DropRules.SMELT, 150);
        assertEquals(List.of("STONE x1"), mine(block(Material.STONE), UNLUCKY, new ItemStack(Material.COBBLESTONE)));
        assertEquals(List.of("SMOOTH_STONE x1"), mine(block(Material.STONE), LUCKY, new ItemStack(Material.COBBLESTONE)));
    }

    @Test
    void anItemThatCannotBeSmeltedStaysAsItIs() {
        hold(ToolKind.PICKAXE, DropRules.SMELT, 100);
        assertEquals(List.of("DIAMOND x1"), mine(block(Material.DIAMOND_ORE), LUCKY, new ItemStack(Material.DIAMOND)));
    }

    @Test
    void fortuneThenSmeltKeepsTheBonusAmount() {
        hold(ToolKind.PICKAXE, DropRules.FORTUNE, 100, DropRules.SMELT, 100);
        assertEquals(List.of("IRON_INGOT x2"), mine(block(Material.IRON_ORE), UNLUCKY, raw(1)));
    }

    // --- placed / young / bone meal ---

    @Test
    void aPlacedBlockGetsNoFortuneAndNoSmelt() {
        hold(ToolKind.PICKAXE, DropRules.FORTUNE, 100, DropRules.SMELT, 100);
        Block ore = block(Material.IRON_ORE);
        tag(ore, BlockTag.PLACED);
        assertEquals(List.of("RAW_IRON x1"), mine(ore, LUCKY, raw(1)));
    }

    @Test
    void aNaturalBlockGetsBoth() {
        hold(ToolKind.PICKAXE, DropRules.FORTUNE, 100, DropRules.SMELT, 100);
        assertEquals(List.of("IRON_INGOT x2"), mine(block(Material.IRON_ORE), LUCKY, raw(1)));
    }

    @Test
    void aBoneMealCropGetsNeitherFortuneNorSmelt() {
        hold(ToolKind.HOE, DropRules.FORTUNE, 100);
        Block crop = crop(Material.WHEAT, -1);
        tag(crop, BlockTag.GROWN_BONEMEAL);
        assertEquals(List.of("WHEAT x2"), mine(crop, LUCKY, wheat(2)));
    }

    @Test
    void aMatureCropGetsFortuneEvenIfPlantedButAYoungOneDoesNot() {
        hold(ToolKind.HOE, DropRules.FORTUNE, 100);
        Block mature = crop(Material.WHEAT, -1);
        tag(mature, BlockTag.PLACED);
        assertEquals(List.of("WHEAT x3"), mine(mature, LUCKY, wheat(2)));
        Block young = crop(Material.WHEAT, 2);
        tag(young, BlockTag.PLACED);
        assertEquals(List.of("WHEAT x2"), mine(young, LUCKY, wheat(2)));
    }

    // --- Silk Touch ---

    @Test
    void silkTouchTurnsOffTheVanillaDrops() {
        hold(ToolKind.PICKAXE, DropRules.SILK_TOUCH, 1);
        BlockBreakEvent event = breakEvent(block(Material.STONE));
        listener(LUCKY, b -> false).onBreak(event);
        assertFalse(event.isDropItems());
    }

    @Test
    void withoutSilkTouchTheVanillaDropsStay() {
        hold(ToolKind.PICKAXE, DropRules.FORTUNE, 100);
        BlockBreakEvent event = breakEvent(block(Material.STONE));
        listener(LUCKY, b -> false).onBreak(event);
        assertTrue(event.isDropItems());
    }

    @Test
    void aCustomBlockKeepsItsOwnDropsUnderSilkTouch() {
        hold(ToolKind.PICKAXE, DropRules.SILK_TOUCH, 1);
        BlockBreakEvent event = breakEvent(block(Material.STONE));
        listener(LUCKY, b -> true).onBreak(event);
        assertTrue(event.isDropItems());
    }

    @Test
    void silkTouchWinsOverFortuneAndSmelt() {
        hold(ToolKind.PICKAXE, DropRules.SILK_TOUCH, 1, DropRules.FORTUNE, 100, DropRules.SMELT, 100);
        assertEquals(List.of("IRON_ORE x1"), mine(block(Material.IRON_ORE), LUCKY, new ItemStack(Material.IRON_ORE)));
    }
}

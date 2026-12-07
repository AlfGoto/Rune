package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import java.util.function.DoubleSupplier;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Affinity on a hoe (docs/jobs/farming.md): in its Place, a harvested crop has a chance of +1 drop. The chance is
 * the stacked percent of every Affinity that applies here ({@link SpeedBonuses#hoeDropPercent}); above 100% each
 * full 100 is a guaranteed extra (Stacking). Like Fortune, a young crop, a bone-meal crop and a placed non-crop
 * block give nothing.
 */
public final class HoeAffinityListener implements Listener {

    private final SpeedBonuses bonuses;
    private final BlockTracker tracker;
    private final DoubleSupplier random;

    /** The block just broken, if it was tagged {@code placed} or {@code grown-bonemeal}. */
    private Block placedBreak;

    private Block bonemealBreak;

    public HoeAffinityListener(SpeedBonuses bonuses, BlockTracker tracker, DoubleSupplier random) {
        this.bonuses = bonuses;
        this.tracker = tracker;
        this.random = random;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        // Read the tags here: Block Tracking clears them at MONITOR, before the drop event.
        placedBreak = tracker.has(event.getBlock(), BlockTag.PLACED) ? event.getBlock() : null;
        bonemealBreak = tracker.has(event.getBlock(), BlockTag.GROWN_BONEMEAL) ? event.getBlock() : null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        boolean placed = placedBreak != null && placedBreak.equals(event.getBlock());
        boolean bonemeal = bonemealBreak != null && bonemealBreak.equals(event.getBlock());
        placedBreak = null;
        bonemealBreak = null;
        var type = event.getBlockState().getType();
        // A berry bush broken by hand gives no Job XP (only the right-click Harvest does), so no extra drop either.
        if (!FarmingCrops.isCrop(type)
                || FarmingCrops.BERRY_PLANTS.contains(type)
                || bonemeal
                || event.getItems().isEmpty()) {
            return;
        }
        if (FarmingCrops.AGE_CROPS.contains(type)) {
            if (!(event.getBlockState().getBlockData() instanceof Ageable crop)
                    || crop.getAge() < crop.getMaximumAge()) {
                return; // a young crop gives nothing
            }
        } else if (placed) {
            return; // a placed pumpkin, melon, cane, cactus or pitcher plant
        }
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        double chance = bonuses.hoeDropPercent(tool, event.getPlayer(), event.getBlock());
        int extra = Stacking.rolls(chance, random);
        if (extra <= 0) {
            return;
        }
        Item first = event.getItems().get(0);
        ItemStack stack = first.getItemStack().clone();
        stack.setAmount(stack.getAmount() + extra);
        first.setItemStack(stack);
    }
}

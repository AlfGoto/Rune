package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.DoubleSupplier;
import org.bukkit.Material;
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
 * Double harvest (Horn of Plenty Trait): a Harvest has a chance to drop twice what it normally does. The effect is a
 * percent chance and stacks (Stacking): each full 100 is a guaranteed double. Only a Harvest counts: a crop at its last
 * growth stage, or a grown fruit or stack plant the player did not place.
 */
public final class DoubleHarvestListener implements Listener {

    /** Effect id: percent chance to double a harvest. */
    public static final String ID = "double_harvest";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final DoubleSupplier random;

    /** The block just broken, if it was tagged {@code placed}. The drop event follows the break event at once. */
    private Block placedBreak;

    public DoubleHarvestListener(ItemRegistry items, ToolLoadout loadout, BlockTracker tracker, DoubleSupplier random) {
        this.items = items;
        this.loadout = loadout;
        this.tracker = tracker;
        this.random = random;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        // Read the tag here: Block Tracking clears it at MONITOR, before the drop event.
        placedBreak = tracker.has(event.getBlock(), BlockTag.PLACED) ? event.getBlock() : null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        boolean placed = placedBreak != null && placedBreak.equals(event.getBlock());
        placedBreak = null;
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (items.of(tool).isEmpty() || !isHarvest(event, placed)) {
            return;
        }
        int extra = Stacking.rolls(Stacking.total(ID, loadout.sources(tool, event.getPlayer())), random);
        if (extra <= 0) {
            return;
        }
        for (Item item : event.getItems()) {
            ItemStack stack = item.getItemStack();
            stack.setAmount(Math.min(stack.getMaxStackSize(), stack.getAmount() * (1 + extra)));
            item.setItemStack(stack);
        }
    }

    private static boolean isHarvest(BlockDropItemEvent event, boolean placed) {
        Material type = event.getBlockState().getType();
        if (FarmingCrops.AGE_CROPS.contains(type)) {
            return event.getBlockState().getBlockData() instanceof Ageable age
                    && age.getAge() == age.getMaximumAge();
        }
        return !placed
                && (FarmingCrops.GROWN_PLANTS.contains(type)
                        || FarmingCrops.STEM_FRUITS.contains(type)
                        || FarmingCrops.STACK_PLANTS.contains(type));
    }
}

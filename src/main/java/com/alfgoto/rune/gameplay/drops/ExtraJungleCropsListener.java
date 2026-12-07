package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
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
 * Extra jungle crops (Jungle Hoe Trait): harvesting a fully grown cocoa pod or a grown bamboo block has a chance of
 * one extra cocoa bean or bamboo. The effect is a percent and stacks (Stacking): above 100 gives several. An unripe
 * pod and a bamboo block the player placed give nothing extra.
 */
public final class ExtraJungleCropsListener implements Listener {

    /** Effect id: percent chance of an extra cocoa bean or bamboo. */
    public static final String ID = "extra_jungle_crops";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final DoubleSupplier random;

    /** The block just broken, if it was tagged {@code placed}. The drop event follows the break event at once. */
    private Block placedBreak;

    public ExtraJungleCropsListener(
            ItemRegistry items, ToolLoadout loadout, BlockTracker tracker, DoubleSupplier random) {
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
        Material type = event.getBlockState().getType();
        Material drop;
        if (type == Material.COCOA && event.getBlockState().getBlockData() instanceof Ageable age
                && age.getAge() == age.getMaximumAge()) {
            drop = Material.COCOA_BEANS;
        } else if (type == Material.BAMBOO && !placed) {
            drop = Material.BAMBOO;
        } else {
            return;
        }
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (items.of(tool).isEmpty()) {
            return;
        }
        int extra = Stacking.rolls(Stacking.total(ID, loadout.sources(tool, event.getPlayer())), random);
        if (extra <= 0) {
            return;
        }
        for (Item item : event.getItems()) {
            ItemStack stack = item.getItemStack();
            if (stack.getType() == drop) {
                stack.setAmount(stack.getAmount() + extra);
                item.setItemStack(stack);
                return;
            }
        }
        Block block = event.getBlock();
        block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), new ItemStack(drop, extra));
    }
}

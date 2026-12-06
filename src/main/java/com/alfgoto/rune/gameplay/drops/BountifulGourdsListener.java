package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.DoubleSupplier;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Extra gourds (Cornucopia Hoe Trait): a grown pumpkin or melon drops more. The effect is a percent and stacks
 * (Stacking): 50 means each drop stack gets +50%, rounded with a random roll (a pumpkin: 50% chance of a second one).
 * Only fruits grown by a stem count: a fruit the player placed gives nothing (docs/jobs/farming.md).
 */
public final class BountifulGourdsListener implements Listener {

    /** Effect id: percent of extra drops from a grown pumpkin or melon. */
    public static final String ID = "bountiful_gourds";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final DoubleSupplier random;

    /** The block just broken, if it was tagged {@code placed}. The drop event follows the break event at once. */
    private Block placedBreak;

    public BountifulGourdsListener(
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
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (placed || !FarmingCrops.STEM_FRUITS.contains(event.getBlockState().getType())
                || items.of(tool).isEmpty()) {
            return;
        }
        double percent = Stacking.total(ID, loadout.sources(tool, event.getPlayer()));
        if (percent <= 0) {
            return;
        }
        for (Item item : event.getItems()) {
            ItemStack stack = item.getItemStack();
            stack.setAmount(stack.getAmount() + extra(stack.getAmount(), percent, random.getAsDouble()));
            item.setItemStack(stack);
        }
    }

    /** {@code amount × percent / 100}, rounded down, plus one more when the roll (0 to 1) is under the remainder. */
    static int extra(int amount, double percent, double roll) {
        double exact = amount * percent / 100.0;
        int whole = (int) Math.floor(exact);
        return roll < exact - whole ? whole + 1 : whole;
    }
}

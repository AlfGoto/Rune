package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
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
 * Triple ores (Briseroc Trait): when an ore drops its items, there is a chance that every drop is tripled.
 * The chance is a percent and stacks (Stacking). One roll per block; above 100% it always triples, never more.
 * Ores the player placed are left alone. Runs before Magnet, so the tripled drops are the ones pulled.
 */
public final class TripleOresListener implements Listener {

    /** Effect id: chance in percent that an ore's drops are tripled. */
    public static final String ID = "triple_ores";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final DoubleSupplier random;

    /** The block just broken, if it was tagged {@code placed}. The drop event follows the break event at once. */
    private Block placedBreak;

    public TripleOresListener(ItemRegistry items, ToolLoadout loadout, BlockTracker tracker, DoubleSupplier random) {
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
        if (placed || !StoneFamily.isOre(event.getBlockState().getType()) || items.of(tool).isEmpty()) {
            return;
        }
        double chance = Stacking.total(ID, loadout.sources(tool, event.getPlayer()));
        if (chance <= 0 || Stacking.rolls(chance, random) == 0) {
            return;
        }
        for (Item item : event.getItems()) {
            ItemStack tripled = item.getItemStack().clone();
            tripled.setAmount(tripled.getAmount() * 3);
            item.setItemStack(tripled);
        }
    }
}

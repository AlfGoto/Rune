package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.trees.TreeScan;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.woodcutting.RelicTraits;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Timberfall (docs/jobs/woodcutting.md): cutting a natural log with the Relic fells the whole tree: every
 * connected log of the same wood type, in every direction (not only above the cut), then the canopy touching
 * them. The Trait value is only a safety cap. Blocks go through {@link BlockBreaker}, so each gives full Job XP,
 * a Cache roll and wears the tool; the drops go to the inventory through the Trait's Magnet binding.
 */
final class TimberfallListener implements Listener {

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final TreeScan scan;
    private final BlockBreaker multiBreak;
    private final Predicate<ItemStack> isBroken;

    TimberfallListener(
            ItemRegistry items,
            ToolLoadout loadout,
            BlockTracker tracker,
            TreeScan scan,
            BlockBreaker multiBreak,
            Predicate<ItemStack> isBroken) {
        this.items = items;
        this.loadout = loadout;
        this.tracker = tracker;
        this.scan = scan;
        this.multiBreak = multiBreak;
        this.isBroken = isBroken;
    }

    @EventHandler
    public void onBlockBreak(RuneBlockBreakEvent event) {
        // Only the player's own break starts a felling: blocks broken by an effect never start another one.
        if (event.cause() != BreakCause.TOOL
                || BlockBreaker.isSingleBlock(event.player())
                || items.of(event.item()).isEmpty()) {
            return;
        }
        Block origin = event.block();
        if (!Tag.LOGS.isTagged(origin.getType()) || tracker.has(origin, BlockTag.PLACED)) {
            return;
        }
        int cap = (int) Math.min(Integer.MAX_VALUE, Stacking.total(
                RelicTraits.TIMBERFALL, loadout.sources(event.item(), event.player())));
        if (cap <= 1) {
            return;
        }
        Set<Block> tree = new LinkedHashSet<>(scan.scan(origin, cap - 1));
        tree.addAll(scan.scanTree(origin, cap - 1));
        tree.remove(origin);
        multiBreak.breakAll(
                event.player(), List.copyOf(tree), tool -> items.of(tool).isPresent() && !isBroken.test(tool));
    }
}

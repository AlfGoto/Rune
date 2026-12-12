package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.VeinScan;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Gourd Vein (Gourd Cleaver Trait, docs/jobs/farming.md): breaking a grown pumpkin or melon also breaks the grown
 * pumpkins and melons connected to it (sides, edges, corners), up to the Trait's value in blocks, the first included.
 * Placed fruits are skipped and stems are never touched (only fruit blocks are scanned). The extra blocks go
 * through {@link BlockBreaker}, so each gives full Job XP, a Cache roll and a Mastery count.
 */
final class GourdVeinListener implements Listener {

    static final String EFFECT_ID = "gourd_vein";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final BlockBreaker multiBreak;
    private final Predicate<ItemStack> isBroken;

    GourdVeinListener(
            ItemRegistry items,
            ToolLoadout loadout,
            BlockTracker tracker,
            BlockBreaker multiBreak,
            Predicate<ItemStack> isBroken) {
        this.items = items;
        this.loadout = loadout;
        this.tracker = tracker;
        this.multiBreak = multiBreak;
        this.isBroken = isBroken;
    }

    @EventHandler
    public void onBlockBreak(RuneBlockBreakEvent event) {
        // Only the player's own break starts a vein: blocks broken by an effect never start another one.
        if (event.cause() != BreakCause.TOOL
                || BlockBreaker.isSingleBlock(event.player())
                || items.of(event.item()).isEmpty()) {
            return;
        }
        Block origin = event.block();
        if (!isGrownGourd(origin)) {
            return;
        }
        int cap = (int) Stacking.total(EFFECT_ID, loadout.sources(event.item(), event.player()));
        if (cap <= 1) {
            return;
        }
        List<Block> vein = VeinScan.find(origin, cap - 1, this::isGrownGourd);
        multiBreak.breakAll(event.player(), vein, tool -> items.of(tool).isPresent() && !isBroken.test(tool));
    }

    /** A pumpkin or melon that no player placed. */
    private boolean isGrownGourd(Block block) {
        return FarmingCrops.STEM_FRUITS.contains(block.getType()) && !tracker.has(block, BlockTag.PLACED);
    }
}

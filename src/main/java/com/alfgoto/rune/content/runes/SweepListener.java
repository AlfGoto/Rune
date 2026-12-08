package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.Predicate;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * The Sweep Rune (docs/jobs/farming.md): harvesting a mature crop with a hoe that has it also harvests the mature
 * crops around, in a 2×2 to 5×5 square (Rank + 1). The shared area rules live in {@link AreaHarvest}.
 */
final class SweepListener implements Listener {

    static final String EFFECT_ID = "sweep";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final AreaHarvest area;
    private final Predicate<ItemStack> isBroken;

    SweepListener(ItemRegistry items, ToolLoadout loadout, AreaHarvest area, Predicate<ItemStack> isBroken) {
        this.items = items;
        this.loadout = loadout;
        this.area = area;
        this.isBroken = isBroken;
    }

    /** Side of the square at the Rank: 2, 3, 4, 5. */
    static int size(int rank) {
        return rank + 1;
    }

    @EventHandler
    public void onBlockBreak(RuneBlockBreakEvent event) {
        // Only the player's own harvest of a mature crop starts a sweep: an effect break never starts another.
        if (event.cause() != BreakCause.TOOL
                || items.of(event.item()).isEmpty()
                || !AreaHarvest.isMature(event.block())) {
            return;
        }
        int rank = (int) Math.round(Stacking.total(EFFECT_ID, loadout.sources(event.item(), event.player())));
        if (rank < 1) {
            return;
        }
        area.harvest(
                event.player(),
                AreaHarvest.square(event.block(), event.player().getFacing(), size(rank)),
                tool -> items.of(tool).isPresent() && !isBroken.test(tool));
    }
}

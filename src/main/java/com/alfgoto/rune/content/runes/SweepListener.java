package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * The Sweep Rune (docs/jobs/farming.md): harvesting a mature crop with a hoe that has it also harvests the mature
 * crops around, in a 2×2 to 5×5 square (Rank + 1). The shared area rules live in {@link AreaHarvest}.
 */
final class SweepListener implements Listener {

    static final String EFFECT_ID = "sweep";

    private final ItemRegistry items;
    private final ActiveEffects effects;
    private final AreaHarvest area;

    SweepListener(ItemRegistry items, ActiveEffects effects, AreaHarvest area) {
        this.items = items;
        this.effects = effects;
        this.area = area;
    }

    /** Side of the square at the Rank: 2, 3, 4, 5. */
    static int size(int rank) {
        return rank + 1;
    }

    @EventHandler
    public void onBlockBreak(RuneBlockBreakEvent event) {
        // Only the player's own harvest of a mature crop starts a sweep: an effect break never starts another.
        if (!BlockBreaker.isToolBreak(event)
                || items.of(event.item()).isEmpty()
                || !AreaHarvest.isMature(event.block())) {
            return;
        }
        int rank = (int) Math.round(Stacking.total(EFFECT_ID, effects.tool(event.player())));
        if (rank < 1) {
            return;
        }
        area.harvest(
                event.player(),
                AreaHarvest.square(event.block(), event.player().getFacing(), size(rank)));
    }
}

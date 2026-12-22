package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.fishing.FishingCatchEvent;
import com.alfgoto.rune.gameplay.fishing.FishingSpots;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.random.RandomGenerator;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Leviathan's Trait: each catch may turn the Fishing Spot gold. The catch that does it was already rolled, so it is
 * not helped. The rod must be in the main hand.
 */
final class LeviathanListener implements Listener {

    /** Its value is the chance in percent. */
    static final String EFFECT_ID = "golden_spot";

    private final ActiveEffects effects;
    private final FishingSpots spots;
    private final int seconds;
    private final RandomGenerator random;

    LeviathanListener(ActiveEffects effects, FishingSpots spots, int seconds, RandomGenerator random) {
        this.effects = effects;
        this.spots = spots;
        this.seconds = seconds;
        this.random = random;
    }

    @EventHandler
    public void onCatch(FishingCatchEvent event) {
        double chance = Stacking.total(EFFECT_ID, effects.tool(event.getPlayer()));
        if (random.nextDouble() * 100 < chance) {
            spots.makeGolden(event.getPlayer(), event.bobber(), seconds);
        }
    }
}

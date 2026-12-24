package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import java.util.List;
import org.bukkit.entity.Player;

/**
 * The beams of one wand shot (docs/jobs/combat-archery/wand-multishot.md): how far they go, how many extra ones
 * Multishot adds, and the round cone they make. The one place to change their number, range or spread (config
 * {@code runes.multishot.wand-step-degrees} and {@code wand-max-degrees}).
 */
record WandBeams(double range, int extra, double stepDegrees, double maxDegrees) {

    /** The beams of a wand with the effects {@code sources} (its Trait range and its Runes). */
    static WandBeams of(RuneConfig config, List<Stacking.Source> sources) {
        return new WandBeams(
                Stacking.total(WandsModule.RANGE_EFFECT, sources),
                Multishot.extra(sources),
                config.runeNumber(Multishot.EFFECT, "wand-step-degrees").orElseThrow(),
                config.runeNumber(Multishot.EFFECT, "wand-max-degrees").orElseThrow());
    }

    /** Fires them all, each one for the full {@code damage}. The one where the player looks is first. */
    List<LaserShot.Beam> fire(LaserShot laser, Player player, String look, double damage) {
        double degrees = Math.min(maxDegrees, Multishot.coneDegrees(extra, stepDegrees, 8));
        return laser.fireCone(player, look, range, damage, extra, degrees);
    }
}

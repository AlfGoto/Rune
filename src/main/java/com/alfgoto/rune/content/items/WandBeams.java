package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.Shotgun;
import java.util.List;
import org.bukkit.entity.Player;

/**
 * The beams of one wand shot (docs/jobs/combat-archery/wand-multishot.md): how far they go, how many extra ones
 * Multishot adds, and the round cone they make. The one place to change their number, range or spread (config
 * {@code runes.multishot.wand-step-degrees} and {@code wand-max-degrees}).
 */
record WandBeams(
        double range, int extra, double stepDegrees, double maxDegrees, int scattered, double scatterDegrees) {

    /** Look of the blast at the wand (visuals.feedback.ShotgunLook). */
    static final String SHOTGUN_LOOK = "shotgun";

    /** The beams of a wand with the effects {@code sources} (its Trait range and its Runes). */
    static WandBeams of(RuneConfig config, List<Stacking.Source> sources) {
        int extra = Multishot.extra(sources);
        double range = Stacking.total(WandsModule.RANGE_EFFECT, sources);
        int rank = Shotgun.rank(sources);
        int scattered = 0;
        double scatterDegrees = 0;
        if (rank > 0) {
            // Shotgun (Cursed): the range malus comes last, over every bonus. All the beams go in one wide cone.
            Shotgun.Numbers numbers = Shotgun.Numbers.of(config);
            range = numbers.range(range, rank);
            scattered = numbers.totalBeams(extra, rank);
            scatterDegrees = numbers.coneAt(rank) / 2;
        }
        return new WandBeams(
                range,
                extra,
                config.runeNumber(Multishot.EFFECT, "wand-step-degrees").orElseThrow(),
                config.runeNumber(Multishot.EFFECT, "wand-max-degrees").orElseThrow(),
                scattered,
                scatterDegrees);
    }

    /** Fires them all, each one for the full {@code damage}. The one where the player looks is first. */
    List<LaserShot.Beam> fire(LaserShot laser, Player player, String look, double damage) {
        if (scattered > 0) {
            EffectUsedEvent.fire(player, SHOTGUN_LOOK, player.getEyeLocation(), List.of(), 0);
            return laser.fireScattered(player, look, range, damage, scattered, scatterDegrees);
        }
        double degrees = Math.min(maxDegrees, Multishot.coneDegrees(extra, stepDegrees, 8));
        return laser.fireCone(player, look, range, damage, extra, degrees);
    }
}

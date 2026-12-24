package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import java.util.List;
import org.bukkit.entity.Player;

/**
 * The beams of one wand shot (docs/jobs/combat-archery/wand-multishot.md): how far they go, how many extra ones
 * Multishot adds, and how far apart they are. The one place to change their number, range or spread. The spread is the
 * Laser Rune's on a bow (config {@code runes.laser.multishot-spread-degrees}): the same narrow fan.
 */
record WandBeams(double range, int extra, double spreadDegrees) {

    /** The beams of a wand with the effects {@code sources} (its Trait range and its Runes). */
    static WandBeams of(RuneConfig config, List<Stacking.Source> sources) {
        return new WandBeams(
                Stacking.total(WandsModule.RANGE_EFFECT, sources),
                Multishot.extra(sources),
                config.runeNumber("laser", "multishot-spread-degrees").orElseThrow());
    }

    /** Fires them all, each one for the full {@code damage}. The one where the player looks is first. */
    List<LaserShot.Beam> fire(LaserShot laser, Player player, String look, double damage) {
        return laser.fireFan(player, look, range, damage, extra, spreadDegrees);
    }
}

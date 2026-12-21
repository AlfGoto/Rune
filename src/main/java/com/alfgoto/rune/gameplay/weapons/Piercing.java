package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import org.bukkit.entity.AbstractArrow;

/**
 * Piercing arrows (Siege Crossbow, docs/jobs/combat-archery.md): the stacked effect total is the number of mobs an
 * arrow goes through, set as the vanilla pierce level. A shot of the player and a shot of a weapon copy both use it.
 */
public final class Piercing {

    /** Effect id of a piercing weapon. */
    public static final String EFFECT = "pierce";

    /** The most the game accepts. */
    private static final int MAX_LEVEL = 127;

    private Piercing() {}

    /** The pierce level of the effect total, 0 to 127. */
    public static int level(List<Stacking.Source> sources) {
        return (int) Math.max(0, Math.min(MAX_LEVEL, Stacking.total(EFFECT, sources)));
    }

    /** Raises the pierce level of {@code arrow} to the weapon's; never lowers it. */
    public static void apply(AbstractArrow arrow, List<Stacking.Source> sources) {
        int level = level(sources);
        if (level > arrow.getPierceLevel()) {
            arrow.setPierceLevel(level);
        }
    }
}

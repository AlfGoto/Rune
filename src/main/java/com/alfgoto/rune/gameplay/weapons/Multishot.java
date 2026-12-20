package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;

/**
 * Multishot maths (docs/jobs/combat-archery.md, "Multishot"): Rank N = N extra projectiles, fanned out in a small cone
 * around the base shot. Pure; the arrows are spawned by {@link MultishotListener}.
 */
public final class Multishot {

    /** Effect id of the Multishot Rune. */
    public static final String EFFECT = "multishot";

    private Multishot() {}

    /** How many extra projectiles the Runes in {@code sources} add (0 when there is no Multishot). */
    public static int extra(List<Stacking.Source> sources) {
        return Math.max(0, (int) Math.round(Stacking.total(EFFECT, sources)));
    }

    /**
     * Yaw offset (degrees) of extra shot {@code index} (0-based): the extra shots alternate right and left of the
     * base shot, each pair {@code stepDegrees} wider, so the base shot stays in the middle.
     */
    public static double yawOffset(int index, double stepDegrees) {
        int ring = index / 2 + 1;
        return (index % 2 == 0 ? 1 : -1) * ring * stepDegrees;
    }
}

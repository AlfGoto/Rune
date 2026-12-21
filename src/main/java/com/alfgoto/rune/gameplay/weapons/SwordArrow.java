package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.IntPredicate;
import java.util.random.RandomGenerator;

/**
 * Sword Arrow maths (docs/jobs/combat-archery.md, "Sword Arrow"). Pure; {@link SwordArrowListener} applies it.
 * The sword's hit is a {@link WeaponCopy} (all its effects); the bow's damage % and the draw multiply it.
 */
public final class SwordArrow {

    /** Effect id of the Sword Arrow Rune. */
    public static final String EFFECT = "sword_arrow";

    /** Player inventory slots, in search order: hotbar left to right (0-8), then the rest of the inventory (9-35). */
    private static final int SLOTS = 36;

    private SwordArrow() {}

    /** The first slot (hotbar first, left to right, then the rest) where {@code carries} is true. */
    public static OptionalInt pickSlot(IntPredicate carries) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (carries.test(slot)) {
                return OptionalInt.of(slot);
            }
        }
        return OptionalInt.empty();
    }

    /**
     * The copy that hits when the flying sword lands: the sword's own copy, with its base damage multiplied by the
     * bow's damage % and the draw force (0 to 1). The sword's damage % is applied later, by {@link WeaponCopy#hitDamage()}.
     */
    public static WeaponCopy shotCopy(WeaponCopy sword, List<Stacking.Source> bowSources, double force) {
        double factor = WeaponDamage.apply(1.0, bowSources) * Math.max(0, Math.min(1, force));
        return new WeaponCopy(
                sword.weapon(), sword.swordLike(), sword.damage() * factor, sword.baseAttackSpeed(), sword.sources());
    }

    /** True when the sword stays in the inventory: the bow's stacked Infinity chance (clamped to 100%). */
    public static boolean keeps(List<Stacking.Source> bowSources, RandomGenerator random) {
        return Infinity.saved(bowSources, random);
    }

    /** True when {@code sources} carry the Rune. */
    public static boolean has(List<Stacking.Source> sources) {
        return Stacking.total(EFFECT, sources) > 0;
    }
}

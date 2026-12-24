package com.alfgoto.rune.gameplay.combat;

import com.alfgoto.rune.text.Text;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;

/**
 * Mobs that only exist as a prop (the solid parts of the parked Flying Sword are invisible Shulkers) are tagged, and
 * every place that picks or changes mobs skips them: targets (Zap, Laser, Turret, Homing, Blade Orbit, Boomerang,
 * Allay), health bars, Danger Level boosts, Kill XP and mob effects. <b>One check for all: {@link #isIgnored}.</b>
 */
public final class IgnoredMobs {

    private static final NamespacedKey KEY = new NamespacedKey(Text.NAMESPACE, "ignored_mob");

    private IgnoredMobs() {}

    /** Tags {@code entity} so Rune never targets, buffs or counts it. */
    public static void mark(Entity entity) {
        entity.getPersistentDataContainer().set(KEY, PersistentDataType.BYTE, (byte) 1);
    }

    /** Takes the tag off a real mob that was only hidden for a while (a swallowed mob). */
    public static void unmark(Entity entity) {
        entity.getPersistentDataContainer().remove(KEY);
    }

    /** True for a tagged prop mob: Rune must ignore it. */
    public static boolean isIgnored(Entity entity) {
        return entity.getPersistentDataContainer().has(KEY, PersistentDataType.BYTE);
    }
}

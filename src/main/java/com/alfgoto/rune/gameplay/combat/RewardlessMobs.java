package com.alfgoto.rune.gameplay.combat;

import com.alfgoto.rune.text.Text;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.persistence.PersistentDataType;

/**
 * Real mobs whose kill pays nothing (the mobs of a Cursed Altar): no Job XP, so no Cache, Quest or Find, and no
 * Smelt or Magnet. Unlike {@link IgnoredMobs}, Runes still target and hurt them.
 */
public final class RewardlessMobs {

    private static final NamespacedKey KEY = new NamespacedKey(Text.NAMESPACE, "rewardless_mob");

    private RewardlessMobs() {}

    /** Tags {@code entity}: killing it pays nothing. */
    public static void mark(Entity entity) {
        entity.getPersistentDataContainer().set(KEY, PersistentDataType.BYTE, (byte) 1);
    }

    /** True for a tagged mob. */
    public static boolean isRewardless(Entity entity) {
        return entity.getPersistentDataContainer().has(KEY, PersistentDataType.BYTE);
    }
}

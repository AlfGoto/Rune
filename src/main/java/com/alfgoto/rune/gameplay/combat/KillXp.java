package com.alfgoto.rune.gameplay.combat;

import org.bukkit.entity.EntityType;

/** Pure maths of the kill XP: base XP x Danger Level bonus x spawner x repeat. */
public final class KillXp {

    private KillXp() {}

    /** The Job XP of a kill. 0 for a mob type with no XP. {@code repeat} comes from {@link KillFarmGuard}. */
    public static double xp(
            KillXpSettings settings, EntityType type, double dangerLevel, boolean fromSpawner, double repeat) {
        double base = settings.mobXp().getOrDefault(type, 0.0);
        if (base <= 0) {
            return 0;
        }
        double danger = 1 + settings.dangerBonus() * Math.max(0, dangerLevel);
        return base * danger * share(settings, fromSpawner, repeat);
    }

    /** How much of a full kill this is, whatever the mob and the Danger Level: less from a spawner or a farm. */
    public static double share(KillXpSettings settings, boolean fromSpawner, double repeat) {
        double spawner = fromSpawner ? settings.spawnerMultiplier() : 1;
        return spawner * repeat;
    }
}

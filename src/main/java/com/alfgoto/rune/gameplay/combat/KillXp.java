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
        double spawner = fromSpawner ? settings.spawnerMultiplier() : 1;
        return base * danger * spawner * repeat;
    }
}

package com.alfgoto.rune.gameplay.playerrunes;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * The damage Resistances: which {@link DamageCause}s each Resistance effect reduces, and the cap on the total.
 * The values are percents of damage removed.
 */
public final class Resistances {

    /** The total reduction of one damage type never passes this, so stacked sources can never give immunity. */
    public static final double MAX_PERCENT = 80;

    private static final Map<String, Set<DamageCause>> CAUSES = buildCauses();

    private static Map<String, Set<DamageCause>> buildCauses() {
        Map<String, Set<DamageCause>> causes = new LinkedHashMap<>();
        causes.put(
                PlayerRuneIds.RESISTANCE_FIRE,
                EnumSet.of(DamageCause.FIRE, DamageCause.FIRE_TICK, DamageCause.LAVA, DamageCause.HOT_FLOOR));
        causes.put(
                PlayerRuneIds.RESISTANCE_BLAST, EnumSet.of(DamageCause.BLOCK_EXPLOSION, DamageCause.ENTITY_EXPLOSION));
        causes.put(PlayerRuneIds.RESISTANCE_PROJECTILE, EnumSet.of(DamageCause.PROJECTILE));
        causes.put(PlayerRuneIds.RESISTANCE_FALL, EnumSet.of(DamageCause.FALL));
        return Collections.unmodifiableMap(causes);
    }

    private Resistances() {}

    /** The Resistance effect ids, each with the causes it reduces. */
    public static Map<String, Set<DamageCause>> causes() {
        return CAUSES;
    }

    /** A stacked value in percent, kept between 0 and {@link #MAX_PERCENT}. */
    public static double clamp(double percent) {
        return Math.max(0, Math.min(MAX_PERCENT, percent));
    }
}

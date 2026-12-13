package com.alfgoto.rune.gameplay.playerrunes;

import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;

/**
 * The damage Protections: which {@link DamageCause}s each Protection effect reduces, and the cap on the total.
 * The values are percents of damage removed.
 */
public final class Protections {

    /** The total reduction of one damage type never passes this, so stacked sources can never give immunity. */
    public static final double MAX_PERCENT = 80;

    /** Damage that no Protection reduces, like vanilla (it ignores armor and enchantments). */
    private static final EnumSet<DamageCause> UNPROTECTED = EnumSet.of(
            DamageCause.VOID,
            DamageCause.KILL,
            DamageCause.SUICIDE,
            DamageCause.STARVATION,
            DamageCause.WORLD_BORDER,
            DamageCause.CUSTOM);

    private static final Map<String, Set<DamageCause>> CAUSES = buildCauses();

    private static Map<String, Set<DamageCause>> buildCauses() {
        Map<String, Set<DamageCause>> causes = new LinkedHashMap<>();
        causes.put(PlayerRuneIds.PROTECTION, EnumSet.complementOf(UNPROTECTED));
        causes.put(
                PlayerRuneIds.FIRE_PROTECTION,
                EnumSet.of(DamageCause.FIRE, DamageCause.FIRE_TICK, DamageCause.LAVA, DamageCause.HOT_FLOOR));
        causes.put(
                PlayerRuneIds.BLAST_PROTECTION, EnumSet.of(DamageCause.BLOCK_EXPLOSION, DamageCause.ENTITY_EXPLOSION));
        causes.put(PlayerRuneIds.PROJECTILE_PROTECTION, EnumSet.of(DamageCause.PROJECTILE));
        causes.put(PlayerRuneIds.FEATHER_FALLING, EnumSet.of(DamageCause.FALL));
        return Collections.unmodifiableMap(causes);
    }

    private Protections() {}

    /** The Protection effect ids, each with the causes it reduces. */
    public static Map<String, Set<DamageCause>> causes() {
        return CAUSES;
    }

    /** A stacked value in percent, kept between 0 and {@link #MAX_PERCENT}. */
    public static double clamp(double percent) {
        return Math.max(0, Math.min(MAX_PERCENT, percent));
    }
}

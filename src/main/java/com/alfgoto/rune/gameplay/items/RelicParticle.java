package com.alfgoto.rune.gameplay.items;

import java.util.Objects;
import org.bukkit.Particle;
import org.jspecify.annotations.Nullable;

/**
 * One particle a Relic shows around the player who holds it (see {@link ToolSpec#withParticles}). Subtle by
 * design: a few particles per pulse, never a cloud.
 *
 * @param particle the vanilla particle
 * @param count particles per pulse
 * @param chance chance in (0, 1] that this particle shows at a given pulse (1 = every pulse, less = a rare pop)
 * @param data extra data some particles need (e.g. a {@code Float} roll for {@code SCULK_CHARGE}, or a {@code Material} for {@code FALLING_DUST}), or {@code null}
 */
public record RelicParticle(Particle particle, int count, double chance, @Nullable Object data) {

    public RelicParticle {
        Objects.requireNonNull(particle, "particle");
        if (count < 1) {
            throw new IllegalArgumentException("Particle count must be at least 1: " + count);
        }
        if (!(chance > 0) || chance > 1) {
            throw new IllegalArgumentException("Particle chance must be in (0, 1]: " + chance);
        }
    }

    /** {@code count} particles at every pulse. */
    public static RelicParticle of(Particle particle, int count) {
        return new RelicParticle(particle, count, 1, null);
    }

    /** {@code count} particles at a pulse, but only with this {@code chance} (a rare pop). */
    public static RelicParticle rare(Particle particle, int count, double chance) {
        return new RelicParticle(particle, count, chance, null);
    }

    /** The same particle with extra data. */
    public RelicParticle withData(Object extra) {
        return new RelicParticle(particle, count, chance, extra);
    }
}

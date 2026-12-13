package com.alfgoto.rune.gameplay.danger;

/** Pure maths of the mob boost (D32): multipliers from a Danger Level, speed capped at a baby zombie. */
public final class MobStats {

    /** Multipliers added as {@code MULTIPLY_SCALAR_1} amounts (0.5 = +50%). */
    public record Boost(double health, double damage, double speed) {}

    /** Numbers from config {@code danger.mob-stats.*}. */
    public record Settings(double healthPerLevel, double damagePerLevel, double speedPerLevel, double maxSpeed) {}

    private MobStats() {}

    /**
     * @param dangerLevel the Danger Level where the mob spawned
     * @param currentSpeed the mob's movement speed value before the boost
     */
    public static Boost boost(Settings settings, double dangerLevel, double currentSpeed) {
        double level = Math.max(0, dangerLevel);
        double speed = level * settings.speedPerLevel();
        if (currentSpeed > 0) {
            // Never above the cap. A mob already above it gets no speed boost (and is not slowed).
            double room = Math.max(0, settings.maxSpeed() / currentSpeed - 1);
            speed = Math.min(speed, room);
        }
        return new Boost(level * settings.healthPerLevel(), level * settings.damagePerLevel(), speed);
    }
}

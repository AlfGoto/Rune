package com.alfgoto.rune.gameplay.agility;

import com.alfgoto.rune.gameplay.jobs.RepeatGuard;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Less movement XP for a player who stays in a small area, so circles and loops are pointless (docs/jobs/agility.md,
 * "XP"). Every few seconds the player's spot goes to a {@link RepeatGuard}: the XP fades out once too many recent
 * spots are close to where they are now, and is full again as soon as they are somewhere else.
 *
 * <p>Quitting forgets nothing (rejoining must not reset it); old spots expire by themselves.
 */
final class SmallArea {

    /**
     * From {@code agility.small-area}.
     *
     * @param radius blocks around the player that count as "the same area"
     * @param fullXpSeconds time in the area that still gives full XP
     * @param fadeSeconds time over which the XP then drops to 0
     * @param memorySeconds how long a spot is remembered
     * @param sampleSeconds time between two remembered spots
     */
    record Settings(double radius, int fullXpSeconds, int fadeSeconds, int memorySeconds, int sampleSeconds) {

        static Settings read(ConfigurationSection root) {
            ConfigurationSection section = root.getConfigurationSection("agility.small-area");
            if (section == null) {
                throw new IllegalStateException("Missing config section agility.small-area");
            }
            return new Settings(
                    section.getDouble("radius"),
                    section.getInt("full-xp-seconds"),
                    Math.max(1, section.getInt("fade-seconds")),
                    section.getInt("memory-seconds"),
                    Math.max(1, section.getInt("sample-seconds")));
        }

        RepeatGuard.Rules rules() {
            return new RepeatGuard.Rules(
                    radius,
                    memorySeconds,
                    Math.ceilDiv(fullXpSeconds, sampleSeconds),
                    (double) sampleSeconds / fadeSeconds,
                    0);
        }
    }

    private record Sample(long millis, double multiplier) {}

    private final RepeatGuard guard;
    private final long sampleMillis;
    private final Map<UUID, Sample> latest = new HashMap<>();

    SmallArea(Settings settings) {
        this.guard = new RepeatGuard(settings.rules());
        this.sampleMillis = settings.sampleSeconds() * 1000L;
    }

    /** The XP multiplier of {@code player} at {@code where}: 1 = full, 0 = none. Call it on every beat. */
    double multiplier(UUID player, Location where, long nowMillis) {
        Sample sample = latest.get(player);
        if (sample == null || nowMillis - sample.millis() >= sampleMillis) {
            sample = new Sample(nowMillis, guard.record(player, where, nowMillis));
            latest.put(player, sample);
        }
        return sample.multiplier();
    }
}

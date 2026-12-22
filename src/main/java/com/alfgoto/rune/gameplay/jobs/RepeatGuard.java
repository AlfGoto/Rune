package com.alfgoto.rune.gameplay.jobs;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Anti-farm for Job XP: the more a player was recently recorded in one small area, the less the next record gives.
 * Kills record each kill (docs/jobs/combat-archery.md, "XP"), movement records where the player is every few seconds
 * (docs/jobs/agility.md, "XP"). Memory only (a restart forgets it). Cheap: a short list per player, pruned on every
 * record.
 */
public final class RepeatGuard {

    /**
     * @param radius blocks: records closer than this to a new one count as "the same spot"
     * @param windowSeconds how long a record is remembered
     * @param freeCount earlier records in the same spot that still give full XP
     * @param step XP share lost for each record past the free ones
     * @param minMultiplier floor of the multiplier
     */
    public record Rules(double radius, int windowSeconds, int freeCount, double step, double minMultiplier) {

        /** Multiplier with {@code nearby} earlier records in the same spot and window. */
        public double multiplier(int nearby) {
            if (nearby < freeCount) {
                return 1;
            }
            return Math.max(minMultiplier, 1 - step * (nearby - freeCount + 1));
        }
    }

    private record Spot(World world, double x, double y, double z, long millis) {}

    private final Rules rules;
    private final Map<UUID, Deque<Spot>> recent = new HashMap<>();

    public RepeatGuard(Rules rules) {
        this.rules = rules;
    }

    /** Records a spot and returns its XP multiplier (1 = full, down to the configured minimum). */
    public double record(UUID player, Location where, long nowMillis) {
        Deque<Spot> spots = recent.computeIfAbsent(player, id -> new ArrayDeque<>());
        long windowMillis = rules.windowSeconds() * 1000L;
        while (!spots.isEmpty() && nowMillis - spots.peekFirst().millis() > windowMillis) {
            spots.pollFirst();
        }
        double radiusSquared = rules.radius() * rules.radius();
        int nearby = 0;
        for (Spot spot : spots) {
            if (!spot.world().equals(where.getWorld())) {
                continue;
            }
            double dx = spot.x() - where.getX();
            double dy = spot.y() - where.getY();
            double dz = spot.z() - where.getZ();
            if (dx * dx + dy * dy + dz * dz <= radiusSquared) {
                nearby++;
            }
        }
        spots.addLast(new Spot(where.getWorld(), where.getX(), where.getY(), where.getZ(), nowMillis));
        return rules.multiplier(nearby);
    }

    /** Forgets a player. */
    public void forget(UUID player) {
        recent.remove(player);
    }
}

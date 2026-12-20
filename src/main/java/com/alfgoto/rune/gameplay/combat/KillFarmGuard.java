package com.alfgoto.rune.gameplay.combat;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * Anti-farm for kills (docs/jobs/combat-archery.md, "XP"): the more a player recently killed in one small area, the
 * less each new kill gives. Memory only (a restart forgets it). Cheap: a short list per player, pruned on every kill.
 */
public final class KillFarmGuard {

    private record Kill(World world, double x, double y, double z, long millis) {}

    private final KillXpSettings settings;
    private final Map<UUID, Deque<Kill>> recent = new HashMap<>();

    public KillFarmGuard(KillXpSettings settings) {
        this.settings = settings;
    }

    /** Records a kill and returns its XP multiplier (1 = full, down to the configured minimum). */
    public double record(UUID player, Location where, long nowMillis) {
        Deque<Kill> kills = recent.computeIfAbsent(player, id -> new ArrayDeque<>());
        long windowMillis = settings.repeatWindowSeconds() * 1000L;
        while (!kills.isEmpty() && nowMillis - kills.peekFirst().millis() > windowMillis) {
            kills.pollFirst();
        }
        double radiusSquared = settings.repeatRadius() * settings.repeatRadius();
        int nearby = 0;
        for (Kill kill : kills) {
            if (!kill.world().equals(where.getWorld())) {
                continue;
            }
            double dx = kill.x() - where.getX();
            double dy = kill.y() - where.getY();
            double dz = kill.z() - where.getZ();
            if (dx * dx + dy * dy + dz * dz <= radiusSquared) {
                nearby++;
            }
        }
        kills.addLast(new Kill(where.getWorld(), where.getX(), where.getY(), where.getZ(), nowMillis));
        return multiplier(settings, nearby);
    }

    /** Multiplier for a kill with {@code nearby} earlier kills in the same spot and window. */
    public static double multiplier(KillXpSettings settings, int nearby) {
        if (nearby < settings.repeatFreeKills()) {
            return 1;
        }
        double value = 1 - settings.repeatStep() * (nearby - settings.repeatFreeKills() + 1);
        return Math.max(settings.repeatMinMultiplier(), value);
    }

    /** Forgets a player (quit). */
    public void forget(UUID player) {
        recent.remove(player);
    }
}

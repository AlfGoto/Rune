package com.alfgoto.rune.gameplay.weapons;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The cap on orbiting swords in the air (docs/jobs/combat-archery/sword-combos.md): Boomerang + Multishot + Blade Orbit
 * must never lag. Every extra orbit (a thrown sword, a parked sword) asks for its swords under its orbit key and gets
 * what is left: at most {@code perOrbit} swords for one orbit, at most {@code total} swords on the whole server, and
 * at most {@code perOwner} swords for one player. Pure, so it is tested without a server.
 */
public final class SwordBudget {

    /** The caps (config {@code runes.sword_combos}). */
    public record Limits(int perOrbit, int perOwner, int total) {}

    private record Grant(UUID owner, int swords) {}

    private final Limits limits;
    private final Map<UUID, Grant> granted = new HashMap<>();

    public SwordBudget(Limits limits) {
        this.limits = limits;
    }

    /**
     * How many of the {@code wanted} swords orbit {@code key} may have now. Keeps the grant of this orbit and asks the
     * others' for what is left. 0 means this orbit does not exist (a new orbit that finds no room is refused).
     */
    public int grant(UUID key, UUID owner, int wanted) {
        Grant mine = granted.get(key);
        int others = 0;
        int ownerOthers = 0;
        for (Map.Entry<UUID, Grant> entry : granted.entrySet()) {
            if (entry.getKey().equals(key)) {
                continue;
            }
            others += entry.getValue().swords();
            if (entry.getValue().owner().equals(owner)) {
                ownerOthers += entry.getValue().swords();
            }
        }
        int allowed = Math.max(
                0, Math.min(Math.min(wanted, limits.perOrbit()), Math.min(limits.total() - others, limits.perOwner() - ownerOthers)));
        if (allowed <= 0) {
            granted.remove(key);
            return 0;
        }
        granted.put(key, new Grant(owner, allowed));
        return allowed;
    }

    /** The orbit is gone: its swords are free for the others. */
    public void release(UUID key) {
        granted.remove(key);
    }

    /** Swords in the air now, all orbits together. */
    public int inAir() {
        return granted.values().stream().mapToInt(Grant::swords).sum();
    }

    public void clear() {
        granted.clear();
    }
}

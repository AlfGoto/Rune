package com.alfgoto.rune.gameplay.farming;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import org.bukkit.Material;

/**
 * Bounty charges (docs/jobs/farming.md): one charge per distinct crop type harvested in the last reset time, up
 * to the most charges. A type's charge lasts the reset time after the last Harvest of that type; harvesting it
 * again only restarts its timer. Charges live in memory only. A type older than the reset time counts as lost
 * even if nobody cleared it yet.
 */
public final class Bounty {

    private final int maxCharges;
    private final long resetMillis;
    private final LongSupplier clock;
    private final Map<UUID, Map<Material, Long>> harvests = new HashMap<>();

    public Bounty(int maxCharges, long resetMillis, LongSupplier clock) {
        if (maxCharges < 1) {
            throw new IllegalArgumentException("Max charges must be at least 1: " + maxCharges);
        }
        if (resetMillis < 1) {
            throw new IllegalArgumentException("Reset time must be at least 1 ms: " + resetMillis);
        }
        this.maxCharges = maxCharges;
        this.resetMillis = resetMillis;
        this.clock = clock;
    }

    public int maxCharges() {
        return maxCharges;
    }

    /** The charges of the player now (0 when they expired): the crop types still fresh, at most the max. */
    public int charges(UUID player) {
        Map<Material, Long> byType = harvests.get(player);
        if (byType == null) {
            return 0;
        }
        long now = clock.getAsLong();
        byType.values().removeIf(at -> now - at >= resetMillis);
        if (byType.isEmpty()) {
            harvests.remove(player);
            return 0;
        }
        return Math.min(maxCharges, byType.size());
    }

    /** Notes a Harvest of a crop type and restarts that type's timer. Returns the charges now. */
    public int harvest(UUID player, Material crop) {
        harvests.computeIfAbsent(player, id -> new EnumMap<>(Material.class)).put(crop, clock.getAsLong());
        return charges(player);
    }

    /** Loses every charge of the player. */
    public void reset(UUID player) {
        harvests.remove(player);
    }

    /** The charges as a number from 0 to 1 (the bounty Scale). */
    public double fraction(UUID player) {
        return (double) charges(player) / maxCharges;
    }
}

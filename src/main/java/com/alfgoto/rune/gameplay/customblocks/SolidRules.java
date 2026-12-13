package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.gameplay.items.HarvestTier;
import java.util.Objects;

/**
 * How a solid Custom Block mines and drops (ADR 0006).
 *
 * @param id the Custom Block id
 * @param hardness like a vanilla block's hardness (deepslate ores 4.5, obsidian 50); sets the mining time
 * @param tier the lowest pickaxe Harvest Tier that gets drops; any other tool is slow and drops nothing
 * @param itemId the Rune item it drops, which places it back (tagged {@code placed}, so no Job XP)
 * @param dropId the Rune item a harvested block drops (the {@code itemId} for a plain ore; raw tungsten for tungsten)
 * @param ore true when the ore sonars (Ore Sense, Warden Pickaxe, Worldheart) see it
 */
public record SolidRules(String id, double hardness, HarvestTier tier, String itemId, String dropId, boolean ore) {

    public SolidRules {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(tier, "tier");
        Objects.requireNonNull(itemId, "itemId");
        Objects.requireNonNull(dropId, "dropId");
        if (!Double.isFinite(hardness) || hardness <= 0) {
            throw new IllegalArgumentException("Hardness must be greater than 0, got " + hardness);
        }
    }

    /** A solid that drops its own item when harvested. */
    public SolidRules(String id, double hardness, HarvestTier tier, String itemId, boolean ore) {
        this(id, hardness, tier, itemId, itemId, ore);
    }
}

package com.alfgoto.rune.gameplay.items;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.Tag;

/**
 * The kind of a Rune Tool: which blocks it mines fast. The item uses the vanilla wooden tool as
 * its base (wooden tools are not Locked Gear); its mining components are replaced.
 *
 * <p>Bow, crossbow, trident, fishing rod and shield have no Active Runes for now (revisit with Archery /
 * Fishing / Combat). A right-click with any Rune Tool triggers all its Active Runes: there are no Active Slots.
 */
public enum ToolKind {
    PICKAXE(Material.WOODEN_PICKAXE, Tag.MINEABLE_PICKAXE),
    AXE(Material.WOODEN_AXE, Tag.MINEABLE_AXE),
    SHOVEL(Material.WOODEN_SHOVEL, Tag.MINEABLE_SHOVEL),
    /** Hoes also mine the slow crops, which vanilla gives to the axe (docs/jobs/farming.md, "Hoes also mine"). */
    HOE(
            Material.WOODEN_HOE,
            Tag.MINEABLE_HOE,
            Material.PUMPKIN,
            Material.MELON,
            Material.COCOA,
            Material.CACTUS,
            Material.BAMBOO);

    private final Material material;
    private final Set<Material> mineable;

    ToolKind(Material material, Tag<Material> mineable, Material... extra) {
        this.material = material;
        Set<Material> blocks = new HashSet<>(mineable.getValues());
        blocks.addAll(Set.of(extra));
        this.mineable = Set.copyOf(blocks);
    }

    /** The vanilla material a Rune Tool of this kind is made on. */
    public Material material() {
        return material;
    }

    /** The blocks this kind of tool mines at its speed: the vanilla tag plus the kind's own additions. */
    public Set<Material> mineable() {
        return mineable;
    }

    /** The kind whose base material is {@code material}, if any. */
    public static Optional<ToolKind> of(Material material) {
        for (ToolKind kind : values()) {
            if (kind.material == material) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }
}

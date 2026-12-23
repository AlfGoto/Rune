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
 * <p>A right-click with any Rune Tool triggers all its Active Runes: there are no Active Slots. On a bow-like weapon
 * and a fishing rod it is sneak + right-click (right-click alone shoots or casts), and on a trident too (right-click
 * alone throws it). The shield is not a Rune Tool.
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
            Material.BAMBOO),
    /** Sword-like weapons mine nothing at speed (docs/jobs/combat-archery.md); they only hit. */
    SWORD(Material.WOODEN_SWORD),
    /** Same vanilla base as the sword: a dagger is told apart by {@link ToolSpec#kind()}. */
    DAGGER(Material.WOODEN_SWORD),
    /** A sword-like weapon that is also thrown and comes back (docs/jobs/combat-archery/trident.md). */
    TRIDENT(Material.TRIDENT),
    /** Bow-like weapons shoot arrows (docs/jobs/combat-archery.md); they mine nothing at speed. */
    BOW(Material.BOW),
    CROSSBOW(Material.CROSSBOW),
    /** A wand fires a laser on right-click (docs/jobs/combat-archery.md); blaze rod base: it has no vanilla use. */
    WAND(Material.BLAZE_ROD),
    /** A rod casts and reels like vanilla (docs/jobs/fishing.md, "Rods"); it mines nothing and has no Mastery. */
    FISHING_ROD(Material.FISHING_ROD);

    private final Material material;
    private final Set<Material> mineable;

    ToolKind(Material material) {
        this.material = material;
        this.mineable = Set.of();
    }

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

    /** True for a weapon (its Mastery counts kills). An axe hits too, but it is a tool: its Mastery counts logs. */
    public boolean isWeapon() {
        return this == SWORD || this == DAGGER || this == TRIDENT || isBowLike();
    }

    /** True for a bow-like weapon: its damage and Attack Speed are about shots, not melee hits. */
    public boolean isBowLike() {
        return this == BOW || this == CROSSBOW || this == WAND;
    }

    /** The first kind whose base material is {@code material} (a sword for a wooden sword), if any. */
    public static Optional<ToolKind> of(Material material) {
        for (ToolKind kind : values()) {
            if (kind.material == material) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }
}

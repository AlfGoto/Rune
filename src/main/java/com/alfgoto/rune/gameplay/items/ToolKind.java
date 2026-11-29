package com.alfgoto.rune.gameplay.items;

import com.alfgoto.rune.foundations.triggers.ClickType;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.Tag;

/**
 * The kind of a Rune Tool: which blocks it mines fast. The item uses the vanilla wooden tool as
 * its base (wooden tools are not Locked Gear); its mining components are replaced.
 */
public enum ToolKind {
    PICKAXE(Material.WOODEN_PICKAXE, Tag.MINEABLE_PICKAXE),
    AXE(Material.WOODEN_AXE, Tag.MINEABLE_AXE),
    SHOVEL(Material.WOODEN_SHOVEL, Tag.MINEABLE_SHOVEL);

    private final Material material;
    private final Tag<Material> mineable;

    ToolKind(Material material, Tag<Material> mineable) {
        this.material = material;
        this.mineable = mineable;
    }

    /** The vanilla material a Rune Tool of this kind is made on. */
    public Material material() {
        return material;
    }

    /**
     * The clicks of the Active Slots, in Rune slot order. One Active Slot per tool: slot 1, bound to right-click
     * (in air or on a block). Tools whose right-click is already their use (bow, crossbow, trident, rod, shield)
     * get no Active Slot for now: revisit when Archery, Fishing and Combat are designed.
     */
    public List<ClickType> activeClicks() {
        return List.of(ClickType.RIGHT);
    }

    /** The vanilla tag of blocks this kind of tool mines. */
    public Tag<Material> mineable() {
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

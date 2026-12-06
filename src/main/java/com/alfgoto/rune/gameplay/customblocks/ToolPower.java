package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.gameplay.items.HarvestTier;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

/**
 * What a held tool is for a Custom Block: its kind, its mining speed and its Harvest Tier rank (-1 = below stone:
 * wooden and golden tools). Rune Tools read their stats; vanilla tools use vanilla's numbers.
 *
 * @param kind the tool kind
 * @param speed the mining speed on its own blocks (vanilla: wood 2, stone 4, iron 6, diamond 8...)
 * @param tierRank -1 below stone, then {@link HarvestTier#ordinal()} (stone 0, iron 1, diamond 2)
 */
public record ToolPower(ToolKind kind, float speed, int tierRank) {

    /** Vanilla tool material name prefix → speed and tier rank. Names, so a missing material never breaks. */
    private static final Map<String, float[]> VANILLA = Map.of(
            "WOODEN", new float[] {2, -1},
            "STONE", new float[] {4, 0},
            "COPPER", new float[] {5, 0},
            "IRON", new float[] {6, 1},
            "GOLDEN", new float[] {12, -1},
            "DIAMOND", new float[] {8, 2},
            "NETHERITE", new float[] {9, 2});

    private static final Map<String, ToolKind> SUFFIXES =
            Map.of("_PICKAXE", ToolKind.PICKAXE, "_AXE", ToolKind.AXE, "_SHOVEL", ToolKind.SHOVEL, "_HOE",
                    ToolKind.HOE);

    /** True when this tool's tier is {@code tier} or higher. */
    public boolean reaches(HarvestTier tier) {
        return tierRank >= tier.ordinal();
    }

    /** The tool in {@code stack}, or empty for anything that is not a tool (hand, blocks, swords...). */
    public static Optional<ToolPower> of(ItemStack stack, ItemRegistry items) {
        if (stack == null || stack.getType().isAir()) {
            return Optional.empty();
        }
        var rune = items.of(stack).flatMap(items::toolStats);
        if (rune.isPresent()) {
            return Optional.of(new ToolPower(rune.get().kind(), rune.get().speed(), rune.get().tier().ordinal()));
        }
        return vanilla(stack.getType());
    }

    static Optional<ToolPower> vanilla(Material material) {
        String name = material.name();
        for (Map.Entry<String, ToolKind> suffix : SUFFIXES.entrySet()) {
            if (!name.endsWith(suffix.getKey())) {
                continue;
            }
            float[] numbers = VANILLA.get(name.substring(0, name.length() - suffix.getKey().length()));
            // "_AXE" also ends "_PICKAXE": only an exact prefix match counts.
            if (numbers != null) {
                return Optional.of(new ToolPower(suffix.getValue(), numbers[0], (int) numbers[1]));
            }
        }
        return Optional.empty();
    }
}

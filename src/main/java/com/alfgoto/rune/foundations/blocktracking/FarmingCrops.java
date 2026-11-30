package com.alfgoto.rune.foundations.blocktracking;

import java.util.Set;
import org.bukkit.Material;

/** The crop blocks of the Farming Job. One list, so a new crop is added once. */
public final class FarmingCrops {

    /** Crops with growth stages: a Harvest is one broken at its last stage. */
    public static final Set<Material> AGE_CROPS = Set.of(
            Material.WHEAT,
            Material.CARROTS,
            Material.POTATOES,
            Material.BEETROOTS,
            Material.NETHER_WART,
            Material.COCOA);

    /** Plants whose grown form is its own block (they have a young crop block before). */
    public static final Set<Material> GROWN_PLANTS = Set.of(Material.TORCHFLOWER, Material.PITCHER_PLANT);

    /** Young crop blocks that bone meal can grow into a {@link #GROWN_PLANTS} block. */
    public static final Set<Material> YOUNG_PLANTS = Set.of(Material.TORCHFLOWER_CROP, Material.PITCHER_CROP);

    private FarmingCrops() {}

    /** Every block bone meal can grow for Farming: tagged {@code grown-bonemeal}. */
    public static boolean growsWithBonemeal(Material material) {
        return AGE_CROPS.contains(material) || GROWN_PLANTS.contains(material) || YOUNG_PLANTS.contains(material);
    }
}

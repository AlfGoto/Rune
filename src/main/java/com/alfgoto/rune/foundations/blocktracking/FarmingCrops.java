package com.alfgoto.rune.foundations.blocktracking;

import java.util.Map;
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
            Material.COCOA,
            Material.SWEET_BERRY_BUSH);

    /** The item that replants each age crop (one seed per replant). */
    public static final Map<Material, Material> SEEDS = Map.of(
            Material.WHEAT, Material.WHEAT_SEEDS,
            Material.CARROTS, Material.CARROT,
            Material.POTATOES, Material.POTATO,
            Material.BEETROOTS, Material.BEETROOT_SEEDS,
            Material.NETHER_WART, Material.NETHER_WART,
            Material.COCOA, Material.COCOA_BEANS);

    /** Plants whose grown form is its own block (they have a young crop block before). */
    public static final Set<Material> GROWN_PLANTS = Set.of(Material.TORCHFLOWER, Material.PITCHER_PLANT);

    /** Young crop blocks that bone meal can grow into a {@link #GROWN_PLANTS} block. */
    public static final Set<Material> YOUNG_PLANTS = Set.of(Material.TORCHFLOWER_CROP, Material.PITCHER_CROP);

    /** Fruits a stem grows. A fruit that grew counts; one a player placed is {@code placed} (0). */
    public static final Set<Material> STEM_FRUITS = Set.of(Material.PUMPKIN, Material.MELON);

    /**
     * Plants that grow in a stack. Every block that grew above the placed base counts, and breaking one makes the
     * blocks above it fall (see {@link #fallsWith(Material, Material)}).
     */
    public static final Set<Material> STACK_PLANTS =
            Set.of(Material.SUGAR_CANE, Material.CACTUS, Material.BAMBOO, Material.KELP, Material.KELP_PLANT);

    /** Berry plants harvested by right-click. Breaking one gives 0: only the right-click Harvest counts. */
    public static final Set<Material> BERRY_PLANTS =
            Set.of(Material.SWEET_BERRY_BUSH, Material.CAVE_VINES, Material.CAVE_VINES_PLANT);

    /** Wild spreading plants: a placed one gives 0, one that spread or generated gives XP. */
    public static final Set<Material> WILD_PLANTS =
            Set.of(Material.BROWN_MUSHROOM, Material.RED_MUSHROOM, Material.SEA_PICKLE);

    private FarmingCrops() {}

    /** True for every crop block that gives Job XP when harvested (not a young plant, which gives 0). */
    public static boolean isCrop(Material material) {
        return AGE_CROPS.contains(material)
                || GROWN_PLANTS.contains(material)
                || STEM_FRUITS.contains(material)
                || STACK_PLANTS.contains(material);
    }

    /** True when {@code above} falls if the {@code broken} block under it is broken (same stack). */
    public static boolean fallsWith(Material broken, Material above) {
        if (!STACK_PLANTS.contains(broken) || !STACK_PLANTS.contains(above)) {
            return false;
        }
        boolean kelp = broken == Material.KELP || broken == Material.KELP_PLANT;
        boolean aboveKelp = above == Material.KELP || above == Material.KELP_PLANT;
        return kelp ? aboveKelp : broken == above;
    }

    /** Blocks that gain one block at a time: tagged {@code grown-natural} when they grow. */
    public static boolean growsOneBlock(Material material) {
        return STEM_FRUITS.contains(material)
                || (STACK_PLANTS.contains(material) && material != Material.KELP_PLANT);
    }

    /** Every block bone meal can grow for Farming: tagged {@code grown-bonemeal}. */
    public static boolean growsWithBonemeal(Material material) {
        return AGE_CROPS.contains(material)
                || GROWN_PLANTS.contains(material)
                || YOUNG_PLANTS.contains(material)
                || material == Material.KELP
                || material == Material.BAMBOO
                || BERRY_PLANTS.contains(material);
    }
}

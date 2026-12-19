package com.alfgoto.rune.content.crafting;

import com.alfgoto.rune.content.items.CoreItemsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/** Registers the core recipes: Mining pickaxes and Components, and the other Jobs' starter and upgrade gear. */
@AutoService(RuneModule.class)
public final class CoreCraftingModule implements RuneModule {

    /**
     * Mining level of each Component (decided by Alfred, 2026-12-19; docs/design-decisions.md). The four common ones
     * are Level 2, the first level a Job page shows. A rarer one comes later, never above the lowest recipe that
     * uses it: Abyssal Plate (first used at 18), Deep Core (Tunneler, 20), Legendary Core (Blueprints, 22).
     */
    private static final int COMPONENT_LEVEL = 2;
    private static final int ABYSSAL_PLATE_LEVEL = 12;
    private static final int DEEP_CORE_LEVEL = 16;
    private static final int LEGENDARY_CORE_LEVEL = 20;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(CraftingModule.class, CoreItemsModule.class, CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RecipeBook book = ctx.get(RecipeBook.class);
        Job mining = ctx.get(JobRegistry.class).registry().get("mining");
        // Flint and Coal pickaxes: first Rune pickaxes, unlocked at Mining 2 (docs/jobs/mining.md).
        // Ingredients are the documented ones; the grid layout is proposed (not in docs).
        book.register(new CraftingRecipe("flint_pickaxe", mining, 2, "flint_pickaxe", 1,
                List.of("FFF", " S ", " S "), Map.of(
                        'F', Ingredient.vanilla(Material.FLINT),
                        'S', Ingredient.vanilla(Material.STICK))));
        book.register(new CraftingRecipe("coal_pickaxe", mining, 2, "coal_pickaxe", 1,
                List.of("CCB", " S ", " S "), Map.of(
                        'C', Ingredient.vanilla(Material.COAL),
                        'B', Ingredient.vanilla(Material.COBBLESTONE),
                        'S', Ingredient.vanilla(Material.STICK))));

        // Obsidian (Mining 18) and Tunneler (Mining 20): Upgrades of Ironbound and Redstone. Layouts proposed.
        // 1.1 D15: tungsten blocks (Epic) replace the diamond blocks (not rarer) of the Epic pickaxes.
        Ingredient tungstenBlocks = Ingredient.rune("tungsten_block");
        book.register(new CraftingRecipe("obsidian_pickaxe", mining, 18, "obsidian_pickaxe", 1,
                List.of("DPD", "GIP"), Map.of(
                        'D', tungstenBlocks,
                        'P', Ingredient.rune("abyssal_plate"),
                        'G', Ingredient.vanilla(Material.GHAST_TEAR),
                        'I', Ingredient.rune("ironbound_pickaxe"))));
        book.register(new CraftingRecipe("tunneler", mining, 20, "tunneler", 1,
                List.of("DKD", "SRK"), Map.of(
                        'D', tungstenBlocks,
                        'K', Ingredient.rune("deep_core"),
                        'S', Ingredient.vanilla(Material.STICKY_PISTON),
                        'R', Ingredient.rune("redstone_pickaxe"))));

        legendaryPickaxes(book, mining);
        fusedPickaxes(book, mining);

        // Ironbound (Mining 5): an Upgrade of the Flint Pickaxe, so its Runes carry over. Layout proposed.
        book.register(new CraftingRecipe("ironbound_pickaxe", mining, 5, "ironbound_pickaxe", 1,
                List.of("III", "HP "), Map.of(
                        'I', Ingredient.vanilla(Material.IRON_INGOT),
                        'H', Ingredient.rune("reinforced_handle"),
                        'P', Ingredient.rune("flint_pickaxe"))));

        lootPickaxes(book, mining);

        // Bone (Mining 7). Ingredients are the documented ones; the grid layouts are proposed.
        book.register(new CraftingRecipe("bone_pickaxe", mining, 7, "bone_pickaxe", 1,
                List.of("BBB", " K ", " H "), Map.of(
                        'B', Ingredient.vanilla(Material.BONE_BLOCK),
                        'K', Ingredient.vanilla(Material.SKELETON_SKULL),
                        'H', Ingredient.rune("reinforced_handle"))));

        // The 7 Components (docs/jobs/mining.md). The ingredients are the documented ones;
        // the grid layouts are proposed; the unlock levels are decided (constants above).
        component(book, mining, COMPONENT_LEVEL, "reinforced_handle", List.of("IL", "SS"), Map.of(
                'S', Ingredient.vanilla(Material.STICK),
                'I', Ingredient.vanilla(Material.IRON_INGOT),
                'L', Ingredient.vanilla(Material.LEATHER)));
        component(book, mining, COMPONENT_LEVEL, "reinforced_lining", List.of("LW", "LI"), Map.of(
                'L', Ingredient.vanilla(Material.LEATHER),
                'W', Ingredient.vanilla(Material.WHITE_WOOL),
                'I', Ingredient.vanilla(Material.IRON_INGOT)));
        component(book, mining, COMPONENT_LEVEL, "gem_setting", List.of(" N ", "NGN", " N "), Map.of(
                'G', Ingredient.vanilla(Material.GOLD_INGOT),
                'N', Ingredient.vanilla(Material.GOLD_NUGGET)));
        component(book, mining, COMPONENT_LEVEL, "echo_lens", List.of("EAE", "ETE"), Map.of(
                'E', Ingredient.vanilla(Material.ECHO_SHARD),
                'A', Ingredient.vanilla(Material.AMETHYST_SHARD),
                'T', Ingredient.vanilla(Material.TINTED_GLASS)));
        component(book, mining, DEEP_CORE_LEVEL, "deep_core", List.of("DAD", "AXA", "DAD"), Map.of(
                'D', Ingredient.vanilla(Material.DEEPSLATE),
                'A', Ingredient.vanilla(Material.AMETHYST_SHARD),
                'X', Ingredient.vanilla(Material.DIAMOND)));
        component(book, mining, ABYSSAL_PLATE_LEVEL, "abyssal_plate", List.of("OCO", "CSC", "OCO"), Map.of(
                'O', Ingredient.vanilla(Material.OBSIDIAN),
                'C', Ingredient.vanilla(Material.CRYING_OBSIDIAN),
                'S', Ingredient.vanilla(Material.NETHERITE_SCRAP)));
        component(book, mining, LEGENDARY_CORE_LEVEL, "legendary_core", List.of("DND", "EHE", "DID"), Map.of(
                'N', Ingredient.vanilla(Material.NETHER_STAR),
                'H', Ingredient.vanilla(Material.DRAGON_HEAD),
                'I', Ingredient.vanilla(Material.NETHERITE_INGOT),
                'D', Ingredient.vanilla(Material.DIAMOND_BLOCK),
                'E', Ingredient.vanilla(Material.ECHO_SHARD)));

        woodcuttingAxes(ctx, book, ctx.get(JobRegistry.class).registry().get("woodcutting"));
        startAxes(book, ctx.get(JobRegistry.class).registry().get("woodcutting"));
        startShovels(book, ctx.get(JobRegistry.class).registry().get("excavation"));
        excavationFusedRelic(book, ctx.get(JobRegistry.class).registry().get("excavation"));
        startHoes(book, ctx.get(JobRegistry.class).registry().get("farming"));
    }

    /**
     * Flint Hoe and Stone Hoe (Farming 2). The ingredients are the documented ones; the grid layouts are
     * proposed (a hoe shape: head on top, two sticks below).
     */
    private static void startHoes(RecipeBook book, Job farming) {
        Ingredient stick = Ingredient.vanilla(Material.STICK);
        book.register(new CraftingRecipe("flint_hoe", farming, 2, "flint_hoe", 1,
                List.of("FF", " S", " S"), Map.of('F', Ingredient.vanilla(Material.FLINT), 'S', stick)));
        book.register(new CraftingRecipe("stone_hoe", farming, 2, "stone_hoe", 1,
                List.of("CCF", " S ", " S "), Map.of(
                        'C', Ingredient.vanilla(Material.COBBLESTONE),
                        'F', Ingredient.vanilla(Material.FLINT),
                        'S', stick)));
        // Farmer's Hoe (Farming 5): an Upgrade of the Flint Hoe, so its Runes carry over.
        book.register(new CraftingRecipe("farmers_hoe", farming, 5, "farmers_hoe", 1,
                List.of("III", "HAB"), Map.of(
                        'I', Ingredient.vanilla(Material.IRON_INGOT),
                        'B', Ingredient.vanilla(Material.HAY_BLOCK),
                        'H', Ingredient.rune("reinforced_handle"),
                        'A', Ingredient.rune("flint_hoe"))));
        // Cornucopia Hoe (Farming 12): an Upgrade of the Farmer's Hoe, so its Runes carry over. Grid decided here.
        // D15: one melon block is Golden Melon Seeds, one pumpkin is Golden Pumpkin Seeds.
        book.register(new CraftingRecipe("cornucopia_hoe", farming, 12, "cornucopia_hoe", 1,
                List.of("MDP", "GAS", " Q "), Map.of(
                        'M', Ingredient.vanilla(Material.MELON),
                        'S', Ingredient.rune("golden_melon_seeds"),
                        'Q', Ingredient.rune("golden_pumpkin_seeds"),
                        'P', Ingredient.vanilla(Material.PUMPKIN),
                        'D', Ingredient.vanilla(Material.DIAMOND),
                        'G', Ingredient.rune("gem_setting"),
                        'A', Ingredient.rune("farmers_hoe"))));
    }

    /**
     * Flint Hatchet and Stone Hatchet (Woodcutting 2) and Woodsman's Axe (5). The ingredients are the documented
     * ones; the grid layouts are proposed (not in docs). Woodsman's consumes the Flint Hatchet (an Upgrade), so its
     * Runes carry over. The Copper Axe recipe is in SpeedToolsModule, next to its item.
     */
    private static void startAxes(RecipeBook book, Job woodcutting) {
        Ingredient stick = Ingredient.vanilla(Material.STICK);
        Ingredient handle = Ingredient.rune("reinforced_handle");
        book.register(new CraftingRecipe("flint_hatchet", woodcutting, 2, "flint_hatchet", 1,
                List.of("FF", "FS", " S"), Map.of('F', Ingredient.vanilla(Material.FLINT), 'S', stick)));
        book.register(new CraftingRecipe("stone_hatchet", woodcutting, 2, "stone_hatchet", 1,
                List.of("CF", "CS", " S"), Map.of(
                        'C', Ingredient.vanilla(Material.COBBLESTONE),
                        'F', Ingredient.vanilla(Material.FLINT),
                        'S', stick)));
        book.register(new CraftingRecipe("woodsmans_axe", woodcutting, 5, "woodsmans_axe", 1,
                List.of("III", "HA "), Map.of(
                        'I', Ingredient.vanilla(Material.IRON_INGOT),
                        'H', handle,
                        'A', Ingredient.rune("flint_hatchet"))));
    }

    /**
     * Flint Spade and Stone Spade (Excavation 2). The ingredients are the documented ones; the grid layouts are
     * proposed (a vertical shovel shape, one head item on top).
     */
    private static void startShovels(RecipeBook book, Job excavation) {
        Ingredient stick = Ingredient.vanilla(Material.STICK);
        book.register(new CraftingRecipe("flint_spade", excavation, 2, "flint_spade", 1,
                List.of(" F ", " S ", " S "), Map.of('F', Ingredient.vanilla(Material.FLINT), 'S', stick)));
        book.register(new CraftingRecipe("stone_spade", excavation, 2, "stone_spade", 1,
                List.of(" C ", " F ", " S "), Map.of(
                        'C', Ingredient.vanilla(Material.COBBLESTONE),
                        'F', Ingredient.vanilla(Material.FLINT),
                        'S', stick)));
        // Ironbound Shovel (Excavation 5): an Upgrade of the Flint Spade, so its Runes carry over. Layout proposed.
        book.register(new CraftingRecipe("ironbound_shovel", excavation, 5, "ironbound_shovel", 1,
                List.of("III", "HS "), Map.of(
                        'I', Ingredient.vanilla(Material.IRON_INGOT),
                        'H', Ingredient.rune("reinforced_handle"),
                        'S', Ingredient.rune("flint_spade"))));
        // Sapper's Shovel (Excavation 18): Ironbound Shovel + 2 Abyssal Plates + 2 diamond blocks + totem of undying.
        // An Upgrade: the Runes of the Ironbound Shovel carry over. Layout mirrors the Heartwood Axe.
        book.register(new CraftingRecipe("sappers_shovel", excavation, 18, "sappers_shovel", 1,
                List.of("DPD", "TSP"), Map.of(
                        'D', Ingredient.vanilla(Material.DIAMOND_BLOCK),
                        'P', Ingredient.rune("abyssal_plate"),
                        'T', Ingredient.vanilla(Material.TOTEM_OF_UNDYING),
                        'S', Ingredient.rune("ironbound_shovel"))));
    }

    /** The Woodcutting axes that have a recipe: the harvest line, then Heartwood and the Fused Relics. */
    private static void woodcuttingAxes(RuneContext ctx, RecipeBook book, Job woodcutting) {
        heartwoodAndFused(book, woodcutting);
        harvestAxes(book, woodcutting);
    }

    /**
     * Orchard (Woodcutting 8), Golden Bough (12) and Verdant (22). The ingredients and levels are the documented
     * ones; the grid layouts are proposed. Golden Bough and Verdant consume the previous axe (an Upgrade), so
     * their Runes carry over.
     */
    private static void harvestAxes(RecipeBook book, Job woodcutting) {
        book.register(new CraftingRecipe("orchard_axe", woodcutting, 8, "orchard_axe", 1,
                List.of("AAI", "AHA", " SS"), Map.of(
                        'A', Ingredient.vanilla(Material.APPLE),
                        'S', Ingredient.vanilla(Material.OAK_SAPLING),
                        'I', Ingredient.vanilla(Material.IRON_INGOT),
                        'H', Ingredient.rune("reinforced_handle"))));
        book.register(new CraftingRecipe("golden_bough", woodcutting, 12, "golden_bough", 1,
                List.of("BBA", "OG "), Map.of(
                        'B', Ingredient.vanilla(Material.GOLD_BLOCK),
                        'A', Ingredient.vanilla(Material.GOLDEN_APPLE),
                        'O', Ingredient.rune("orchard_axe"),
                        'G', Ingredient.rune("gem_setting"))));
        book.register(new CraftingRecipe("verdant_axe", woodcutting, 22, "verdant_axe", 1,
                List.of("DSE", "PBP"), Map.of(
                        'D', Ingredient.vanilla(Material.DIAMOND_BLOCK),
                        'S', Ingredient.rune("golden_sapling"),
                        'E', Ingredient.vanilla(Material.ENCHANTED_GOLDEN_APPLE),
                        'P', Ingredient.rune("abyssal_plate"),
                        'B', Ingredient.rune("golden_bough"))));
    }

    /** Heartwood (Woodcutting 18) and the Fused Relics. */
    private static void heartwoodAndFused(RecipeBook book, Job woodcutting) {
        // Heartwood (Woodcutting 18): Woodsman's Axe + 2 Abyssal Plates + 1 diamond block + 1 Golden Log (D15) + totem of undying.
        // An Upgrade: the Runes of the Woodsman's Axe carry over.
        book.register(new CraftingRecipe("heartwood_axe", woodcutting, 18, "heartwood_axe", 1,
                List.of("DPG", "TAP"), Map.of(
                        'D', Ingredient.vanilla(Material.DIAMOND_BLOCK),
                        'G', Ingredient.rune("golden_log"),
                        'P', Ingredient.rune("abyssal_plate"),
                        'T', Ingredient.vanilla(Material.TOTEM_OF_UNDYING),
                        'A', Ingredient.rune("woodsmans_axe"))));
        fusedRelics(book, woodcutting);
    }

    /**
     * Rift (Excavation 25, the level a Relic can drop at; no Blueprint): Sandworm + Tidecarver + 2 Legendary Cores +
     * netherite blocks + beacon + heavy core + enchanted golden apple. The docs listed 4 netherite blocks and 2
     * beacons, but a grid has 9 cells, so it is 2 + 2 + 2 + 1 + 1 + 1 (decided, docs/jobs/excavation.md), like the
     * Woodcutting Fused Relics.
     */
    private static void excavationFusedRelic(RecipeBook book, Job excavation) {
        book.register(new CraftingRecipe("rift", excavation, 25, "rift", 1,
                List.of("STC", "NBN", "CHA"), Map.of(
                        'S', Ingredient.rune("sandworm"),
                        'T', Ingredient.rune("tidecarver"),
                        'C', Ingredient.rune("legendary_core"),
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'B', Ingredient.vanilla(Material.BEACON),
                        'H', Ingredient.vanilla(Material.HEAVY_CORE),
                        'A', Ingredient.vanilla(Material.ENCHANTED_GOLDEN_APPLE))));
    }

    /**
     * Worldfeller and Grovewarden (Woodcutting 25, the level a Relic can drop at; no Blueprint). Each consumes its
     * two Relics. The docs listed 12 ingredients (2 Legendary Cores, 4 netherite blocks, 2 beacons...) but a grid has
     * 9 cells, so it is 2 Relics + 2 Legendary Cores + 2 netherite blocks + 1 beacon + 1 heavy core + 1 enchanted
     * golden apple (decided, docs/jobs/woodcutting.md).
     */
    private static void fusedRelics(RecipeBook book, Job woodcutting) {
        Ingredient core = Ingredient.rune("legendary_core");
        Ingredient netherite = Ingredient.vanilla(Material.NETHERITE_BLOCK);
        Ingredient beacon = Ingredient.vanilla(Material.BEACON);
        Ingredient heavy = Ingredient.vanilla(Material.HEAVY_CORE);
        Ingredient apple = Ingredient.vanilla(Material.ENCHANTED_GOLDEN_APPLE);
        book.register(new CraftingRecipe("worldfeller", woodcutting, 25, "worldfeller", 1,
                List.of("TCE", "NBN", "CHA"), Map.of(
                        'T', Ingredient.rune("timberfall"),
                        'E', Ingredient.rune("evokers_hatchet"),
                        'C', core,
                        'N', netherite,
                        'B', beacon,
                        'H', heavy,
                        'A', apple)));
        book.register(new CraftingRecipe("grovewarden", woodcutting, 25, "grovewarden", 1,
                List.of("KCM", "NBN", "CHA"), Map.of(
                        'K', Ingredient.rune("creaking_axe"),
                        'M', Ingredient.rune("motherroot"),
                        'C', core,
                        'N', netherite,
                        'B', beacon,
                        'H', heavy,
                        'A', apple)));
    }

    /**
     * Magnetite (Mining 8), Geode (12) and Ender (22): the Loot line. Geode consumes the Magnetite Pickaxe and
     * Ender the Geode Pickaxe (Upgrades, so Runes carry over). Ingredients are the documented ones; grids are in
     * docs/jobs/mining.md.
     */
    private static void lootPickaxes(RecipeBook book, Job mining) {
        book.register(new CraftingRecipe("magnetite_pickaxe", mining, 8, "magnetite_pickaxe", 1,
                List.of("RCR", " R ", " H "), Map.of(
                        'R', Ingredient.vanilla(Material.RAW_IRON_BLOCK),
                        'C', Ingredient.vanilla(Material.COMPASS),
                        'H', Ingredient.rune("reinforced_handle"))));
        book.register(new CraftingRecipe("geode_pickaxe", mining, 12, "geode_pickaxe", 1,
                List.of("AAA", "DPG"), Map.of(
                        'A', Ingredient.vanilla(Material.AMETHYST_BLOCK),
                        'D', Ingredient.vanilla(Material.DIAMOND),
                        'P', Ingredient.rune("magnetite_pickaxe"),
                        'G', Ingredient.rune("gem_setting"))));
        book.register(new CraftingRecipe("ender_pickaxe", mining, 22, "ender_pickaxe", 1,
                List.of("ESE", "BPB", " C "), Map.of(
                        'C', Ingredient.vanilla(Material.ENDER_CHEST),
                        'E', Ingredient.vanilla(Material.ENDER_EYE),
                        'S', Ingredient.vanilla(Material.SHULKER_SHELL),
                        'B', Ingredient.rune("tungsten_block"),
                        'P', Ingredient.rune("geode_pickaxe"))));
    }

    /**
     * Briseroc (Mining 22 Blueprint, see {@code CoreBlueprintsModule}). It consumes the Obsidian Pickaxe (an
     * Upgrade, so Runes carry over). Grid in docs/jobs/mining.md.
     */
    private static void legendaryPickaxes(RecipeBook book, Job mining) {
        Ingredient beacon = Ingredient.vanilla(Material.BEACON);
        Ingredient core = Ingredient.rune("legendary_core");
        book.register(CraftingRecipe.blueprint("briseroc", mining, "briseroc", 1,
                List.of("NHN", "BCB", " O "), Map.of(
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'H', Ingredient.vanilla(Material.HEART_OF_THE_SEA),
                        'B', beacon,
                        'C', core,
                        'O', Ingredient.rune("obsidian_pickaxe"))));
    }

    /**
     * Worldheart (Mining 25, the Relic level): the two Mining Relics fuse. Both are consumed (an Upgrade, so Runes
     * carry over). The 3x3 grid has 9 cells: the 16 echo shards and 2 of the 4 netherite blocks of the docs do not
     * fit and are left out (the Legendary Cores already hold 4 echo shards). Grid in docs/jobs/mining.md.
     */
    private static void fusedPickaxes(RecipeBook book, Job mining) {
        book.register(new CraftingRecipe("worldheart", mining, 25, "worldheart", 1,
                List.of("NWN", "CHC", "BSB"), Map.of(
                        'W', Ingredient.rune("warden_pickaxe"),
                        'S', Ingredient.rune("starbreaker"),
                        'C', Ingredient.rune("legendary_core"),
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'B', Ingredient.vanilla(Material.BEACON),
                        'H', Ingredient.vanilla(Material.HEAVY_CORE))));
    }

    /** Components are shared by every Job; the recipe is attached to Mining, whose doc defines it. */
    private static void component(
            RecipeBook book, Job mining, int level, String id, List<String> shape,
            Map<Character, Ingredient> ingredients) {
        book.register(new CraftingRecipe(id, mining, level, id, 1, shape, ingredients));
    }
}

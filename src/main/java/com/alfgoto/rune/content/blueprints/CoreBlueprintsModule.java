package com.alfgoto.rune.content.blueprints;

import com.alfgoto.rune.content.crafting.CoreCraftingModule;
import com.alfgoto.rune.content.items.CoreItemsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprint;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * Registers the Blueprint item and one test Blueprint (4 stone → Test Item). The real Blueprints (Briseroc,
 * Elder Axe, the armor ones) come with the content tickets of their gear.
 */
@AutoService(RuneModule.class)
public final class CoreBlueprintsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                BlueprintsModule.class, CoreItemsModule.class, CoreJobsModule.class, CoreCraftingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        // Model "blueprint": paper + an ink drawing of the item, picked from the Blueprint id
        // (BlueprintModelRenderer, tools/texture-gen/v3/blueprints.py). test_blueprint shows the plain paper.
        ctx.get(ItemRegistry.class)
                .register(new RuneItem(Blueprints.ITEM_ID, Rarity.LEGENDARY, Material.NAME_TAG, "blueprint"));
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(
                        "test_blueprint",
                        ctx.get(JobRegistry.class).registry().get("mining"),
                        "test_item",
                        1,
                        List.of("SS", "SS"),
                        Map.of('S', Ingredient.vanilla(Material.STONE))));
        ctx.get(Blueprints.class).register(new Blueprint("test_blueprint"));

        // Elder Axe: Heartwood Axe + Legendary Core + 2 beacons + 2 netherite blocks + creaking heart. Its Blueprint is
        // given at Woodcutting Level 22 (config blueprints.milestones).
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(
                        "elder_axe",
                        ctx.get(JobRegistry.class).registry().get("woodcutting"),
                        "elder_axe",
                        1,
                        List.of("NBN", "LAB", "C  "),
                        Map.of(
                                'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                                'B', Ingredient.vanilla(Material.BEACON),
                                'C', Ingredient.vanilla(Material.CREAKING_HEART),
                                'L', Ingredient.rune("legendary_core"),
                                'A', Ingredient.rune("heartwood_axe"))));
        ctx.get(Blueprints.class).register(new Blueprint("elder_axe"));

        // Horn of Plenty: Cornucopia Hoe + Legendary Core + 2 beacons + 2 netherite blocks + enchanted golden apple.
        // Its Blueprint is given at Farming Level 22 (config blueprints.milestones).
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(
                        "horn_of_plenty",
                        ctx.get(JobRegistry.class).registry().get("farming"),
                        "horn_of_plenty",
                        1,
                        List.of("NBN", "LHB", "G  "),
                        Map.of(
                                'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                                'B', Ingredient.vanilla(Material.BEACON),
                                'G', Ingredient.vanilla(Material.ENCHANTED_GOLDEN_APPLE),
                                'L', Ingredient.rune("legendary_core"),
                                'H', Ingredient.rune("cornucopia_hoe"))));
        ctx.get(Blueprints.class).register(new Blueprint("horn_of_plenty"));

        // Given at Mining 22 (config blueprints.milestones).
        ctx.get(Blueprints.class).register(new Blueprint("briseroc"));
        miningArmor(
                ctx.get(RecipeBook.class),
                ctx.get(Blueprints.class),
                ctx.get(JobRegistry.class).registry().get("mining"));
    }

    /**
     * The four Legendary Mining armor pieces (docs/jobs/mining.md). Each Upgrades the Epic piece and needs its
     * Blueprint. The grids are small calls (can be tuned later). Sources: Crown = Ancient City chests and Heart =
     * Mining Level 30 are in config (structure-loot, blueprints.milestones); Roots and Step have no source wired yet.
     */
    private static void miningArmor(RecipeBook book, Blueprints blueprints, Job mining) {
        Ingredient netherite = Ingredient.vanilla(Material.NETHERITE_BLOCK);
        Ingredient core = Ingredient.rune("legendary_core");
        Ingredient beacon = Ingredient.vanilla(Material.BEACON);
        armor(book, blueprints, mining, "crown_of_the_depths", List.of("NWN", "HCB"), Map.of(
                'N', netherite, 'W', Ingredient.vanilla(Material.WITHER_SKELETON_SKULL),
                'H', Ingredient.rune("abyssal_helm"), 'C', core, 'B', beacon));
        armor(book, blueprints, mining, "heart_of_the_mountain", List.of("NEN", "BCB", " H "), Map.of(
                'N', netherite, 'E', Ingredient.vanilla(Material.EMERALD_BLOCK),
                'H', Ingredient.rune("abyssal_cuirass"), 'C', core, 'B', beacon));
        armor(book, blueprints, mining, "roots_of_the_world", List.of("NRN", "LCB", "R  "), Map.of(
                'N', netherite, 'R', Ingredient.vanilla(Material.MANGROVE_ROOTS),
                'L', Ingredient.rune("abyssal_leggings"), 'C', core, 'B', beacon));
        armor(book, blueprints, mining, "step_of_the_chasm", List.of("NYN", "FCB"), Map.of(
                'N', netherite, 'Y', Ingredient.vanilla(Material.HONEY_BLOCK),
                'F', Ingredient.rune("abyssal_boots"), 'C', core, 'B', beacon));
    }

    private static void armor(
            RecipeBook book,
            Blueprints blueprints,
            Job mining,
            String id,
            List<String> shape,
            Map<Character, Ingredient> ingredients) {
        book.register(CraftingRecipe.blueprint(id, mining, id, 1, shape, ingredients));
        blueprints.register(new Blueprint(id));
    }
}

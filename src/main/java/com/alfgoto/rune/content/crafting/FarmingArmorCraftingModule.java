package com.alfgoto.rune.content.crafting;

import com.alfgoto.rune.content.blueprints.CoreBlueprintsModule;
import com.alfgoto.rune.content.items.CoreItemsModule;
import com.alfgoto.rune.content.items.FarmingArmorModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprint;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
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

/**
 * Recipes of the Farming armor (Bounty). Common pieces (Farming 3): the grid layouts and the extra ingredient are
 * not in docs; they are small decisions (leather plus wheat).
 */
@AutoService(RuneModule.class)
public final class FarmingArmorCraftingModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                CraftingModule.class,
                CoreItemsModule.class,
                FarmingArmorModule.class,
                CoreJobsModule.class,
                BlueprintsModule.class,
                CoreBlueprintsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RecipeBook book = ctx.get(RecipeBook.class);
        Job farming = ctx.get(JobRegistry.class).registry().get("farming");
        Map<Character, Ingredient> ing =
                Map.of('L', Ingredient.vanilla(Material.LEATHER), 'W', Ingredient.vanilla(Material.WHEAT));

        // Common: 4 leather + 1 wheat / 6 leather + 2 wheat / 5 leather + 2 wheat / 4 leather + 2 wheat.
        recipe(book, farming, "gardeners_cap", List.of("LWL", "L L"), ing);
        recipe(book, farming, "gardeners_vest", List.of("L L", "WLW", "LLL"), ing);
        recipe(book, farming, "gardeners_trousers", List.of("LLL", "L L", "W W"), ing);
        recipe(book, farming, "gardeners_boots", List.of("L L", "L L", "W W"), ing);

        // Uncommon (Farming 7): the Common piece + a Reinforced Lining + one block. Each is an Upgrade.
        Ingredient lining = Ingredient.rune("reinforced_lining");
        upgrade(book, farming, 7, "orchardists_hat", "gardeners_cap", Material.HAY_BLOCK, lining);
        upgrade(book, farming, 7, "orchardists_jerkin", "gardeners_vest", Material.MELON, lining);
        upgrade(book, farming, 7, "orchardists_leggings", "gardeners_trousers", Material.PUMPKIN, lining);
        upgrade(book, farming, 7, "orchardists_boots", "gardeners_boots", Material.DRIED_KELP_BLOCK, lining);

        // Rare (Farming 12): the Uncommon piece + a Gem Setting + one golden food. Each is an Upgrade.
        Ingredient setting = Ingredient.rune("gem_setting");
        upgrade(book, farming, 12, "agronomists_hood", "orchardists_hat", Material.GOLDEN_CARROT, setting);
        upgrade(book, farming, 12, "agronomists_cuirass", "orchardists_jerkin", Material.GLISTERING_MELON_SLICE, setting);
        upgrade(book, farming, 12, "agronomists_leggings", "orchardists_leggings", Material.GOLDEN_APPLE, setting);
        upgrade(book, farming, 12, "agronomists_boots", "orchardists_boots", Material.HONEY_BOTTLE, setting);

        // Epic (Farming 18): the Rare piece + an Abyssal Plate + 2 diamond blocks. No crop item. Each is an Upgrade.
        Ingredient plate = Ingredient.rune("abyssal_plate");
        Ingredient block = Ingredient.vanilla(Material.DIAMOND_BLOCK);
        epic(book, farming, "verdant_helm", "agronomists_hood", plate, block);
        epic(book, farming, "verdant_cuirass", "agronomists_cuirass", plate, block);
        epic(book, farming, "verdant_leggings", "agronomists_leggings", plate, block);
        epic(book, farming, "verdant_boots", "agronomists_boots", plate, block);

        // Legendary (Blueprint required): the Epic piece + a Legendary Core + 2 netherite blocks. No crop item. The
        // grid is a small decision. The Blueprint id is the recipe id.
        Ingredient core = Ingredient.rune("legendary_core");
        Ingredient netherite = Ingredient.vanilla(Material.NETHERITE_BLOCK);
        Blueprints blueprints = ctx.get(Blueprints.class);
        legendary(book, blueprints, farming, "crown_of_plenty", "verdant_helm", core, netherite);
        legendary(book, blueprints, farming, "mantle_of_the_harvest", "verdant_cuirass", core, netherite);
        legendary(book, blueprints, farming, "meadow_stride", "verdant_leggings", core, netherite);
        legendary(book, blueprints, farming, "furrow_step", "verdant_boots", core, netherite);
    }

    private static void legendary(
            RecipeBook book,
            Blueprints blueprints,
            Job job,
            String id,
            String previous,
            Ingredient core,
            Ingredient netherite) {
        book.register(CraftingRecipe.blueprint(id, job, id, 1, List.of("NPN", "C  "), Map.of(
                'N', netherite, 'P', Ingredient.rune(previous), 'C', core)));
        blueprints.register(new Blueprint(id));
    }

    private static void epic(
            RecipeBook book, Job job, String id, String previous, Ingredient plate, Ingredient block) {
        book.register(new CraftingRecipe(id, job, 18, id, 1, List.of("XCX", "P  "), Map.of(
                'X', block, 'C', Ingredient.rune(previous), 'P', plate)));
    }

    private static void upgrade(
            RecipeBook book, Job job, int level, String id, String previous, Material food, Ingredient extra) {
        book.register(new CraftingRecipe(id, job, level, id, 1, List.of("CRB"), Map.of(
                'C', Ingredient.rune(previous), 'R', extra, 'B', Ingredient.vanilla(food))));
    }

    private static void recipe(
            RecipeBook book, Job job, String id, List<String> shape, Map<Character, Ingredient> ing) {
        book.register(new CraftingRecipe(id, job, 3, id, 1, shape, ing));
    }
}

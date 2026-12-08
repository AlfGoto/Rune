package com.alfgoto.rune.content.crafting;

import com.alfgoto.rune.content.blueprints.CoreBlueprintsModule;
import com.alfgoto.rune.content.items.CoreItemsModule;
import com.alfgoto.rune.content.items.ExcavationArmorModule;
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
 * Recipes of the Excavation armor (Trove). Common pieces (Excavation 3) need no Find. The grid layouts and the
 * extra ingredients are not in docs; they are small decisions (leather plus flint, clay, string).
 */
@AutoService(RuneModule.class)
public final class ExcavationArmorCraftingModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                CraftingModule.class,
                CoreItemsModule.class,
                ExcavationArmorModule.class,
                CoreJobsModule.class,
                BlueprintsModule.class,
                CoreBlueprintsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RecipeBook book = ctx.get(RecipeBook.class);
        Job excavation = ctx.get(JobRegistry.class).registry().get("excavation");
        Ingredient leather = Ingredient.vanilla(Material.LEATHER);

        // Common: 4 leather + 1 flint / 6 leather + 2 clay balls / 5 leather + 2 string / 4 leather + 2 flint.
        recipe(book, excavation, "diggers_cap", List.of("LFL", "L L"), Map.of(
                'L', leather, 'F', Ingredient.vanilla(Material.FLINT)));
        recipe(book, excavation, "diggers_vest", List.of("L L", "CLC", "LLL"), Map.of(
                'L', leather, 'C', Ingredient.vanilla(Material.CLAY_BALL)));
        recipe(book, excavation, "diggers_trousers", List.of("LLL", "L L", "S S"), Map.of(
                'L', leather, 'S', Ingredient.vanilla(Material.STRING)));
        recipe(book, excavation, "diggers_boots", List.of("L L", "L L", "F F"), Map.of(
                'L', leather, 'F', Ingredient.vanilla(Material.FLINT)));

        // Uncommon (Excavation 7): the Common piece + a Reinforced Lining + one Find. Each is an Upgrade.
        Ingredient lining = Ingredient.rune("reinforced_lining");
        upgrade(book, excavation, 7, "delvers_hood", "diggers_cap", "ancient_bone", lining);
        upgrade(book, excavation, 7, "delvers_jerkin", "diggers_vest", "truffle", lining);
        upgrade(book, excavation, 7, "delvers_leggings", "diggers_trousers", "raw_nugget", lining);
        upgrade(book, excavation, 7, "delvers_boots", "diggers_boots", "seashell", lining);

        // Rare (Excavation 12): the Uncommon piece + a Gem Setting + one Find. Each is an Upgrade.
        Ingredient setting = Ingredient.rune("gem_setting");
        upgrade(book, excavation, 12, "geologists_helm", "delvers_hood", "amber", setting);
        upgrade(book, excavation, 12, "geologists_cuirass", "delvers_jerkin", "fulgurite", setting);
        upgrade(book, excavation, 12, "geologists_leggings", "delvers_leggings", "frost_crystal", setting);
        upgrade(book, excavation, 12, "geologists_boots", "delvers_boots", "fossil", setting);

        // Epic (Excavation 18): the Rare piece + an Abyssal Plate + 2 diamond blocks. No Find. Each is an Upgrade.
        Ingredient plate = Ingredient.rune("abyssal_plate");
        Ingredient block = Ingredient.vanilla(Material.DIAMOND_BLOCK);
        epic(book, excavation, "telluric_helm", "geologists_helm", plate, block);
        epic(book, excavation, "telluric_cuirass", "geologists_cuirass", plate, block);
        epic(book, excavation, "telluric_leggings", "geologists_leggings", plate, block);
        epic(book, excavation, "telluric_boots", "geologists_boots", plate, block);

        // Legendary (Blueprint required): the Epic piece + Legendary Core + 2 netherite blocks + one Find. The grid and
        // the Finds are small decisions. The Blueprint id is the recipe id.
        Ingredient core = Ingredient.rune("legendary_core");
        Ingredient netherite = Ingredient.vanilla(Material.NETHERITE_BLOCK);
        Blueprints blueprints = ctx.get(Blueprints.class);
        legendary(book, blueprints, excavation, "crown_of_the_deep_earth", "telluric_helm", "fossil", core, netherite);
        legendary(
                book, blueprints, excavation, "heart_of_the_earth", "telluric_cuirass", "crystallized_soul", core,
                netherite);
        legendary(book, blueprints, excavation, "dune_stride", "telluric_leggings", "fulgurite", core, netherite);
        legendary(book, blueprints, excavation, "sand_step", "telluric_boots", "seashell", core, netherite);
    }

    private static void legendary(
            RecipeBook book,
            Blueprints blueprints,
            Job job,
            String id,
            String previous,
            String find,
            Ingredient core,
            Ingredient netherite) {
        book.register(CraftingRecipe.blueprint(id, job, id, 1, List.of("NPN", "CF "), Map.of(
                'N', netherite, 'P', Ingredient.rune(previous), 'C', core, 'F', Ingredient.rune(find))));
        blueprints.register(new Blueprint(id));
    }

    private static void epic(
            RecipeBook book, Job job, String id, String previous, Ingredient plate, Ingredient block) {
        book.register(new CraftingRecipe(id, job, 18, id, 1, List.of("XCX", "P  "), Map.of(
                'X', block, 'C', Ingredient.rune(previous), 'P', plate)));
    }

    private static void recipe(
            RecipeBook book, Job job, String id, List<String> shape, Map<Character, Ingredient> ing) {
        book.register(new CraftingRecipe(id, job, 3, id, 1, shape, ing));
    }

    private static void upgrade(
            RecipeBook book, Job job, int level, String id, String previous, String find, Ingredient extra) {
        book.register(new CraftingRecipe(id, job, level, id, 1, List.of("CFR"), Map.of(
                'C', Ingredient.rune(previous), 'F', Ingredient.rune(find), 'R', extra)));
    }
}

package com.alfgoto.rune.content.crafting;

import com.alfgoto.rune.content.items.CoreItemsModule;
import com.alfgoto.rune.content.items.ExcavationArmorModule;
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

/**
 * Recipes of the Common Excavation armor (Excavation 3). Common pieces need no Find. The grid layouts and the
 * extra ingredients are not in docs; they are small decisions (leather plus flint, clay, string).
 */
@AutoService(RuneModule.class)
public final class ExcavationArmorCraftingModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                CraftingModule.class, CoreItemsModule.class, ExcavationArmorModule.class, CoreJobsModule.class);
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
    }

    private static void recipe(
            RecipeBook book, Job job, String id, List<String> shape, Map<Character, Ingredient> ing) {
        book.register(new CraftingRecipe(id, job, 3, id, 1, shape, ing));
    }
}

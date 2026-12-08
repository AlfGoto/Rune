package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Everflow Bucket (docs/jobs/farming.md): Epic, a plain Rune item (no Capacity, no Runes) with a water bucket as
 * base. Recipe (Farming 20): a water bucket in the centre and 8 blue ice around it. The click is in
 * {@link EverflowBucketListener}.
 */
@AutoService(RuneModule.class)
public final class EverflowBucketModule implements RuneModule {

    public static final String ID = "everflow_bucket";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, CraftingModule.class, CoreItemsModule.class, CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(new RuneItem(ID, Rarity.EPIC, Material.WATER_BUCKET, ID));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("farming"), 20, ID, 1,
                List.of("BBB", "BWB", "BBB"), Map.of(
                        'B', Ingredient.vanilla(Material.BLUE_ICE),
                        'W', Ingredient.vanilla(Material.WATER_BUCKET))));

        ctx.listen(new EverflowBucketListener(items));
    }
}

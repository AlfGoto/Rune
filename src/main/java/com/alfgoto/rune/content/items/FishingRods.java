package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.gameplay.blueprints.Blueprint;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Map;

/** Adds a craftable fishing rod (docs/services/fishing-rods.md). Its Blueprint is then fished up by itself. */
final class FishingRods {

    private FishingRods() {}

    /** The rod, its recipe (unlocked by its Blueprint) and its Blueprint. {@code id} is also the model. */
    static void register(
            RuneContext ctx,
            String id,
            Rarity rarity,
            ToolSpec spec,
            List<String> shape,
            Map<Character, Ingredient> ingredients) {
        ctx.get(ItemRegistry.class).register(RuneItem.tool(id, rarity, ToolKind.FISHING_ROD, id, spec));
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(id, FishingJobModule.FISHING, id, 1, shape, ingredients));
        ctx.get(Blueprints.class).register(new Blueprint(id));
    }
}

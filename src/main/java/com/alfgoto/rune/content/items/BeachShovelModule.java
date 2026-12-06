package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.ExcavationFindsModule;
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
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Beach Shovel (docs/jobs/excavation.md): Uncommon, iron tier, Capacity 6. Affinity: Beach (the value of an
 * Affinity Rune at Rank 1) and Dolphin's Grace in water (water does not slow swimming). Recipe (Excavation 6):
 * 4 sand + 2 Seashells + 1 nautilus shell + Reinforced Handle (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class BeachShovelModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class,
                ExcavationFindsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double affinity = ctx.config().speedRunes().affinityPerRank();
        ctx.get(ItemRegistry.class).register(RuneItem.tool("beach_shovel", Rarity.UNCOMMON, ToolKind.SHOVEL,
                "beach_shovel",
                ToolSpec.DEFAULT.withTrait("beach_shovel", 0,
                        TraitBinding.always("affinity_beach", affinity),
                        TraitBinding.always(HeldTraits.WATER_STRIDE, 1))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("beach_shovel",
                ctx.get(JobRegistry.class).registry().get("excavation"), 6, "beach_shovel", 1,
                List.of("SNS", "SES", "EH "), Map.of(
                        'S', Ingredient.vanilla(Material.SAND),
                        'N', Ingredient.vanilla(Material.NAUTILUS_SHELL),
                        'E', Ingredient.rune("seashell"),
                        'H', Ingredient.rune("reinforced_handle"))));
    }
}

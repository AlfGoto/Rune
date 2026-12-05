package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.ExcavationFindsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.finds.FindChance;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Prospector's Shovel (docs/jobs/excavation.md): Uncommon, iron tier, Capacity 6, a Trait that raises the Find
 * chance (the {@code find_chance} Effect, {@link FindChance#ID}). Number: config
 * {@code traits.prospectors_shovel.find_chance_percent}. Recipe (Excavation 8): 3 Ancient Bones + 2 gravel + 1 iron
 * ingot + Reinforced Handle (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class ProspectorShovelModule implements RuneModule {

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
        double chance = ctx.config().traitNumber("prospectors_shovel", "find_chance_percent", 50);
        ctx.get(ItemRegistry.class).register(RuneItem.tool(
                "prospectors_shovel", Rarity.UNCOMMON, ToolKind.SHOVEL, "prospectors_shovel",
                ToolSpec.DEFAULT.withTrait("prospectors_shovel", 0, TraitBinding.always(FindChance.ID, chance))
                        .described("chance", chance)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("prospectors_shovel",
                ctx.get(JobRegistry.class).registry().get("excavation"), 8, "prospectors_shovel", 1,
                List.of("BBB", "GIG", " H "), Map.of(
                        'B', Ingredient.rune("ancient_bone"),
                        'G', Ingredient.vanilla(Material.GRAVEL),
                        'I', Ingredient.vanilla(Material.IRON_INGOT),
                        'H', Ingredient.rune("reinforced_handle"))));
    }
}

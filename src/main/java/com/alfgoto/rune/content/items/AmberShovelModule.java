package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.ExcavationFindsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.excavation.PoisonImmunityListener;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Amber Shovel (docs/jobs/excavation.md): Rare, diamond tier, Capacity 10. Trait: Affinity Jungle (the value of
 * an Affinity Rune at Rank 1) and poison immunity while it is in the main hand. Recipe (Excavation 10): 3 Ambers +
 * 2 jungle logs + 1 diamond + Gem Setting (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class AmberShovelModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class,
                ExcavationFindsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double affinity = ctx.config().speedRunes().affinityPerRank();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool("amber_shovel", Rarity.RARE, ToolKind.SHOVEL, "amber_shovel",
                ToolSpec.DEFAULT.withTrait("amber_shovel", 0,
                                TraitBinding.always("affinity_jungle", affinity),
                                TraitBinding.always(PoisonImmunityListener.POISON_IMMUNITY, 1))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("amber_shovel",
                ctx.get(JobRegistry.class).registry().get("excavation"), 10, "amber_shovel", 1,
                List.of("AAA", "LGL", " D "), Map.of(
                        'A', Ingredient.rune("amber"),
                        'L', Ingredient.vanilla(Material.JUNGLE_LOG),
                        'G', Ingredient.rune("gem_setting"),
                        'D', Ingredient.vanilla(Material.DIAMOND))));

        PoisonImmunityListener immunity = new PoisonImmunityListener(
                ctx.plugin(), items, ctx.get(ToolLoadout.class), ctx.get(BrokenToolListener.class)::isBroken);
        ctx.listen(immunity);
        immunity.start();
    }
}

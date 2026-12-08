package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.ExcavationFindsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.excavation.SoulStrideTask;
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
 * The Soul Shovel (docs/jobs/excavation.md): Epic, diamond tier, Capacity 14. Trait: Affinity Soul Sand Valley (the
 * value of an Affinity Rune at Rank 1) and never slowed on soul sand and soul soil while it is in the main hand.
 * Recipe (Excavation 18): 3 Crystallized Souls + 2 soul sand + 2 Abyssal Plates + 2 diamond blocks (4 soul sand do
 * not fit a 3x3 grid with the rest; decided, same as the Rift).
 */
@AutoService(RuneModule.class)
public final class SoulShovelModule implements RuneModule {

    static final String ID = "soul_shovel";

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
        items.register(RuneItem.tool(ID, Rarity.EPIC, ToolKind.SHOVEL, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always("affinity_soul_sand_valley", affinity),
                                TraitBinding.always(SoulStrideTask.SOUL_STRIDE, 1))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("excavation"), 18, ID, 1,
                List.of("SSS", "PUP", "DUD"), Map.of(
                        'S', Ingredient.rune("crystallized_soul"),
                        'P', Ingredient.rune("abyssal_plate"),
                        'U', Ingredient.vanilla(Material.SOUL_SAND),
                        'D', Ingredient.vanilla(Material.DIAMOND_BLOCK))));

        new SoulStrideTask(
                ctx.plugin(), items, ctx.get(ToolLoadout.class), ctx.get(BrokenToolListener.class)::isBroken)
                .start();
    }
}

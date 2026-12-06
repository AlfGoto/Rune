package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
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
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Material;

/**
 * The Panner's Shovel (docs/jobs/excavation.md): Rare, diamond tier, Capacity 10. Trait: gravel and sand have a
 * chance to drop a gold or iron nugget ({@link NuggetDropListener#ID}, config
 * {@code traits.panners_shovel.nugget_chance_percent}). An Upgrade of the Prospector's Shovel (Excavation 12): the
 * Prospector's Shovel + 3 Raw Nuggets + 1 diamond + Gem Setting (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class PannersShovelModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                CraftingModule.class,
                RunesModule.class,
                BlockTrackingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class,
                ProspectorShovelModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double chance = ctx.config().traitNumber("panners_shovel", "nugget_chance_percent", 3);
        ctx.get(ItemRegistry.class).register(RuneItem.tool(
                "panners_shovel", Rarity.RARE, ToolKind.SHOVEL, "panners_shovel",
                ToolSpec.DEFAULT.withTrait("panners_shovel", 0, TraitBinding.always(NuggetDropListener.ID, chance))
                        .described("chance", chance)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("panners_shovel",
                ctx.get(JobRegistry.class).registry().get("excavation"), 12, "panners_shovel", 1,
                List.of("NNN", "PDG"), Map.of(
                        'N', Ingredient.rune("raw_nugget"),
                        'P', Ingredient.rune("prospectors_shovel"),
                        'D', Ingredient.vanilla(Material.DIAMOND),
                        'G', Ingredient.rune("gem_setting"))));

        double area = ctx.plugin().getConfig().getDouble("finds.area-multiplier", 0.25);
        ctx.listen(new NuggetDropListener(
                ctx.get(ItemRegistry.class),
                ctx.get(ToolLoadout.class),
                ctx.get(BlockTracker.class),
                () -> area,
                () -> ThreadLocalRandom.current().nextDouble()));
    }
}

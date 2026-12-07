package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.drops.ExtraJungleCropsListener;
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
 * The Jungle Hoe (docs/jobs/farming.md): Rare, diamond tier, Capacity 10. Trait: Affinity Jungle (the value of an
 * Affinity Rune at Rank 1) and a chance of an extra cocoa bean or bamboo (config {@code traits.jungle_hoe}).
 * Recipe (Farming 10): 3 bamboo blocks + 2 jungle logs + 1 diamond + Gem Setting (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class JungleHoeModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double affinity = ctx.config().speedRunes().affinityPerRank();
        double extra = ctx.config().traitNumber("jungle_hoe", "extra_percent", 50);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool("jungle_hoe", Rarity.RARE, ToolKind.HOE, "jungle_hoe",
                ToolSpec.DEFAULT.withTrait("jungle_hoe", 0,
                                TraitBinding.always("affinity_jungle", affinity),
                                TraitBinding.always(ExtraJungleCropsListener.ID, extra))
                        .described("affinity", affinity)
                        .described("extra", extra)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("jungle_hoe",
                ctx.get(JobRegistry.class).registry().get("farming"), 10, "jungle_hoe", 1,
                List.of("BBB", "LGL", " D "), Map.of(
                        'B', Ingredient.vanilla(Material.BAMBOO_BLOCK),
                        'L', Ingredient.vanilla(Material.JUNGLE_LOG),
                        'G', Ingredient.rune("gem_setting"),
                        'D', Ingredient.vanilla(Material.DIAMOND))));

        ctx.listen(new ExtraJungleCropsListener(
                items,
                ctx.get(ToolLoadout.class),
                ctx.get(BlockTracker.class),
                () -> ThreadLocalRandom.current().nextDouble()));
    }
}

package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.finds.ExcavationFindsModule;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.excavation.FrostWalkerListener;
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
 * The Frost Shovel (docs/jobs/excavation.md): Rare, diamond tier, Capacity 10. Trait: Affinity Frozen Peaks (the
 * value of an Affinity Rune at Rank 1) and Frost Walker (water freezes under your feet while it is in the main
 * hand). Config: {@code traits.frost_shovel.radius}. Recipe (Excavation 14): 3 Frost Crystals + 2 packed ice +
 * 1 diamond + Gem Setting (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class FrostShovelModule implements RuneModule {

    static final String ID = "frost_shovel";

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
        double radius = ctx.config().traitNumber("frost_shovel", "radius", 2);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(ID, Rarity.RARE, ToolKind.SHOVEL, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always("affinity_frozen_peaks", affinity),
                                TraitBinding.always(FrostWalkerListener.FROST_WALKER, radius))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("excavation"), 14, ID, 1,
                List.of("FFF", "PGP", " D "), Map.of(
                        'F', Ingredient.rune("frost_crystal"),
                        'P', Ingredient.vanilla(Material.PACKED_ICE),
                        'G', Ingredient.rune("gem_setting"),
                        'D', Ingredient.vanilla(Material.DIAMOND))));

        ctx.listen(new FrostWalkerListener(
                items, ctx.get(ToolLoadout.class), ctx.get(BrokenToolListener.class)::isBroken));
    }
}

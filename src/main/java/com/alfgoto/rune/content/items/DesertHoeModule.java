package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.farming.CactusImmunityListener;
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
 * The Desert Hoe (docs/jobs/farming.md): Rare, diamond tier, Capacity 10. Trait: Affinity Desert (the
 * {@code affinity_desert} speed effect, Desert + Badlands Place, Rank 1 value) and cacti do not hurt while it is in
 * the main hand. Recipe (Farming 13): 3 cacti + 2 sandstone + 1 diamond + Gem Setting (the grid is proposed).
 */
@AutoService(RuneModule.class)
public final class DesertHoeModule implements RuneModule {

    static final String ID = "desert_hoe";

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
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(ID, Rarity.RARE, ToolKind.HOE, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always("affinity_desert", affinity),
                                TraitBinding.always(CactusImmunityListener.CACTUS_IMMUNITY, 1))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("farming"), 13, ID, 1,
                List.of("CCC", "SGS", " D "), Map.of(
                        'C', Ingredient.vanilla(Material.CACTUS),
                        'S', Ingredient.vanilla(Material.SANDSTONE),
                        'G', Ingredient.rune("gem_setting"),
                        'D', Ingredient.vanilla(Material.DIAMOND))));

        ctx.listen(new CactusImmunityListener(
                items, ctx.get(ToolLoadout.class), ctx.get(BrokenToolListener.class)::isBroken));
    }
}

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
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Ocean Hoe (docs/jobs/farming.md): Rare, diamond tier, Capacity 10. Trait: Affinity Ocean (on a hoe, +1 drop
 * chance in the Ocean Place) and no underwater mining penalty while held. Recipe (Farming 12): 3 dried kelp blocks
 * + 2 sea pickles + 1 diamond + Gem Setting (the grid is a small decision by Claude).
 */
@AutoService(RuneModule.class)
public final class OceanHoeModule implements RuneModule {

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
        items.register(RuneItem.tool("ocean_hoe", Rarity.RARE, ToolKind.HOE, "ocean_hoe",
                ToolSpec.DEFAULT.withTrait("ocean_hoe", 0,
                                TraitBinding.always(BiomePickaxeTraits.AFFINITY_OCEAN, affinity),
                                TraitBinding.always(HeldTraits.NO_WATER_PENALTY, 1))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe("ocean_hoe",
                ctx.get(JobRegistry.class).registry().get("farming"), 12, "ocean_hoe", 1,
                List.of("KKK", "PGP", " D "), Map.of(
                        'K', Ingredient.vanilla(Material.DRIED_KELP_BLOCK),
                        'P', Ingredient.vanilla(Material.SEA_PICKLE),
                        'G', Ingredient.rune("gem_setting"),
                        'D', Ingredient.vanilla(Material.DIAMOND))));
    }
}

package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.drops.ExtraJungleCropsListener;
import com.alfgoto.rune.gameplay.farming.CactusImmunityListener;
import com.alfgoto.rune.gameplay.farming.NetherFireResistanceListener;
import com.alfgoto.rune.gameplay.farming.UndergroundNightVisionListener;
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
 * Demeter's Hoe (docs/jobs/farming.md): Legendary, diamond tier, Capacity 18. Affinity everywhere (always on, the
 * Yggdrasil rule) and every extra of the 5 hoes it consumes, without their drawbacks: the extra cocoa and bamboo of
 * the Jungle Hoe, no cactus damage, Fire Resistance in the Nether, no underwater penalty, Night Vision underground.
 * The listeners of those hoes read the Trait bindings, so this item only declares them. Recipe (Farming 18, the
 * level of its last ingredient, the Mushroom Hoe; no Blueprint): the 5 hoes + Legendary Core + 2 beacons (8 cells).
 */
@AutoService(RuneModule.class)
public final class DemetersHoeModule implements RuneModule {

    static final String ID = "demeters_hoe";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                BiomePickaxeRulesModule.class,
                JungleHoeModule.class,
                DesertHoeModule.class,
                NetherHoeModule.class,
                OceanHoeModule.class,
                MushroomHoeModule.class,
                CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double affinity = ctx.config().traitNumber("demeters_hoe", "affinity", 25);
        double extra = ctx.config().traitNumber("jungle_hoe", "extra_percent", 50);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.HOE, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always(BiomePickaxeTraits.AFFINITY_EVERYWHERE, affinity),
                                TraitBinding.always(ExtraJungleCropsListener.ID, extra),
                                TraitBinding.always(CactusImmunityListener.CACTUS_IMMUNITY, 1),
                                TraitBinding.always(NetherFireResistanceListener.NETHER_FIRE_RESISTANCE, 1),
                                TraitBinding.always(HeldTraits.NO_WATER_PENALTY, 1),
                                TraitBinding.always(UndergroundNightVisionListener.TRAIT, 1))
                        .described("affinity", affinity)));

        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("farming"), 18, ID, 1,
                List.of("JDN", "BLB", "OM "), Map.of(
                        'J', Ingredient.rune("jungle_hoe"),
                        'D', Ingredient.rune("desert_hoe"),
                        'N', Ingredient.rune("nether_hoe"),
                        'O', Ingredient.rune("ocean_hoe"),
                        'M', Ingredient.rune("mushroom_hoe"),
                        'L', Ingredient.rune("legendary_core"),
                        'B', Ingredient.vanilla(Material.BEACON))));
    }
}

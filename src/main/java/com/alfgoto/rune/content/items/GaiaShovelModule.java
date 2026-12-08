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
import com.alfgoto.rune.gameplay.excavation.PoisonImmunityListener;
import com.alfgoto.rune.gameplay.excavation.SoulStrideTask;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * Gaia's Shovel (docs/jobs/excavation.md), mirrors Worldpick and Yggdrasil: Legendary, diamond tier, Capacity 18.
 * Affinity everywhere (always on, no Place check) plus every extra of its 5 shovels, without drawbacks: Dolphin's
 * Grace in water (Beach), poison immunity (Amber), lightning immunity and thunderstorm speed (Fulgurite), Frost
 * Walker (Frost), never slowed on soul sand (Soul). The listeners of those extras read the Trait ids, so they work
 * here with no extra code. Numbers: config {@code traits.gaia_shovel}, {@code traits.fulgurite_shovel},
 * {@code traits.frost_shovel}. Recipe (Excavation 18, the level of its last ingredient, the Soul Shovel): the 5
 * shovels + Legendary Core + 2 beacons + 1 emerald block. Every shovel is consumed (an Upgrade).
 */
@AutoService(RuneModule.class)
public final class GaiaShovelModule implements RuneModule {

    static final String ID = "gaia_shovel";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                RunesModule.class,
                SpeedModule.class,
                CraftingModule.class,
                CoreItemsModule.class,
                CoreJobsModule.class,
                ExcavationFindsModule.class,
                BeachShovelModule.class,
                AmberShovelModule.class,
                FulguriteShovelModule.class,
                FrostShovelModule.class,
                SoulShovelModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double affinity = ctx.config().traitNumber("gaia_shovel", "affinity", 25);
        double thunder = ctx.config().traitNumber("fulgurite_shovel", "thunder_percent", 30);
        double radius = ctx.config().traitNumber("frost_shovel", "radius", 2);
        ctx.get(ItemRegistry.class).register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.SHOVEL, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0,
                                TraitBinding.always(BiomePickaxeTraits.AFFINITY_EVERYWHERE, affinity),
                                TraitBinding.always(HeldTraits.WATER_STRIDE, 1),
                                TraitBinding.always(PoisonImmunityListener.POISON_IMMUNITY, 1),
                                TraitBinding.always(FulguriteShovelModule.LIGHTNING_IMMUNITY, 1),
                                TraitBinding.always(FulguriteShovelModule.THUNDER_SPEED, thunder),
                                TraitBinding.always(FrostWalkerListener.FROST_WALKER, radius),
                                TraitBinding.always(SoulStrideTask.SOUL_STRIDE, 1))
                        .described("affinity", affinity)));

        Ingredient beacon = Ingredient.vanilla(Material.BEACON);
        ctx.get(RecipeBook.class).register(new CraftingRecipe(ID,
                ctx.get(JobRegistry.class).registry().get("excavation"), 18, ID, 1,
                List.of("BAF", "ELE", "SMC"), Map.of(
                        'B', Ingredient.rune("beach_shovel"),
                        'A', Ingredient.rune("amber_shovel"),
                        'F', Ingredient.rune("fulgurite_shovel"),
                        'C', Ingredient.rune("frost_shovel"),
                        'S', Ingredient.rune("soul_shovel"),
                        'L', Ingredient.rune("legendary_core"),
                        'E', beacon,
                        'M', Ingredient.vanilla(Material.EMERALD_BLOCK))));
    }
}

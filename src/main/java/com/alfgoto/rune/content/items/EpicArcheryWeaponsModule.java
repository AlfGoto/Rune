package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CombatJobsModule;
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
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.traits.TraitsModule;
import com.alfgoto.rune.gameplay.weapons.Infinity;
import com.alfgoto.rune.gameplay.weapons.Piercing;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Material;

/**
 * The Epic Archery weapons (docs/jobs/combat-archery.md, "Archery weapons"): Siege Crossbow (Archery 19, bolts pierce,
 * {@link PierceListener}) and Storm Bow (Archery 20, lightning where an arrow lands, {@link ArrowLightningListener}).
 * Stats come from {@code ToolKind} and the Rarity. Numbers: config {@code traits.siege_crossbow},
 * {@code traits.storm_bow}.
 */
@AutoService(RuneModule.class)
public final class EpicArcheryWeaponsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CombatJobsModule.class,
                WeaponsModule.class, ActiveEffectsModule.class, RareArcheryWeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        var cfg = ctx.config();

        double pierce = cfg.traitNumber("siege_crossbow", "pierce");
        items.register(RuneItem.tool("siege_crossbow", Rarity.EPIC, ToolKind.CROSSBOW, "siege_crossbow",
                ToolSpec.DEFAULT.withTrait("siege_crossbow", 0, TraitBinding.always(Piercing.EFFECT, pierce))));
        ctx.listen(new PierceListener(effects));

        double chance = cfg.traitNumber("storm_bow", "chance_percent");
        double infinity = cfg.traitNumber("storm_bow", "infinity_percent");
        items.register(RuneItem.tool("storm_bow", Rarity.EPIC, ToolKind.BOW, "storm_bow",
                ToolSpec.DEFAULT
                        .withTrait("storm_bow", 0,
                                TraitBinding.always(ArrowLightningListener.EFFECT, chance),
                                TraitBinding.always(Infinity.EFFECT, infinity))
                        .described("chance", chance)
                        .described("infinity", infinity)));
        ctx.listen(new ArrowLightningListener(ctx.plugin(), effects, ctx.get(WeaponCopies.class),
                cfg.traitNumber("storm_bow", "radius"), cfg.traitNumber("storm_bow", "lightning_damage"),
                () -> ThreadLocalRandom.current().nextDouble() * 100));

        recipes(ctx);
    }

    /** Recipes from the doc; the grids are small decisions. */
    private static void recipes(RuneContext ctx) {
        RecipeBook book = ctx.get(RecipeBook.class);
        Job archery = ctx.get(JobRegistry.class).registry().get("archery");
        Ingredient plate = Ingredient.rune("abyssal_plate");
        Ingredient block = Ingredient.vanilla(Material.DIAMOND_BLOCK);
        book.register(new CraftingRecipe("siege_crossbow", archery, 19, "siege_crossbow", 1,
                List.of("BWB", "P P"), Map.of('B', block, 'W', Ingredient.rune("repeater"), 'P', plate)));
        book.register(new CraftingRecipe("storm_bow", archery, 20, "storm_bow", 1,
                List.of("BLB", "PWP"), Map.of(
                        'B', block, 'L', Ingredient.vanilla(Material.LIGHTNING_ROD),
                        'P', plate, 'W', Ingredient.rune("longbow"))));
    }
}

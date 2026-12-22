package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.CraftingRecipe;
import com.alfgoto.rune.gameplay.crafting.Ingredient;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.durability.Unbreaking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.traits.TraitsModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.Burning;
import com.alfgoto.rune.gameplay.weapons.BurningModule;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WitherModule;
import com.alfgoto.rune.gameplay.weapons.Withering;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Epic Combat weapons (docs/jobs/combat-archery.md, "Combat weapons"): Obsidian Blade (Combat 18, Unbreaking 95%,
 * -20% Attack Speed) and Phantom Dagger (Combat 20, invisible 3 s after a kill, mobs lose track). Both are Upgrades
 * (the Runes carry over). Numbers: config {@code traits.obsidian_blade}, {@code traits.phantom_dagger}.
 */
@AutoService(RuneModule.class)
public final class EpicCombatWeaponsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CombatJobsModule.class,
                WitherModule.class, BurningModule.class, RareCombatWeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        var cfg = ctx.config();

        // Obsidian Blade: only bindings. Unbreaking and WeaponStats do the rest.
        double unbreaking = cfg.traitNumber("obsidian_blade", "unbreaking_percent");
        double slower = cfg.traitNumber("obsidian_blade", "attack_speed_penalty");
        items.register(RuneItem.tool("obsidian_blade", Rarity.EPIC, ToolKind.SWORD, "obsidian_blade",
                ToolSpec.DEFAULT
                        .withTrait("obsidian_blade", 0,
                                TraitBinding.always(Unbreaking.ID, unbreaking),
                                TraitBinding.always(AttackSpeed.EFFECT, -slower))
                        .described("unbreaking", unbreaking)
                        .described("slower", slower)));

        // Phantom Dagger: PhantomListener hides the player after a kill.
        double seconds = cfg.traitNumber("phantom_dagger", "seconds");
        double radius = cfg.traitNumber("phantom_dagger", "radius");
        items.register(RuneItem.tool("phantom_dagger", Rarity.EPIC, ToolKind.DAGGER, "phantom_dagger",
                ToolSpec.DEFAULT
                        .withTrait("phantom_dagger", 0, TraitBinding.always(PhantomListener.CLOAK, seconds))
                        .described("seconds", seconds)));
        ctx.listen(new PhantomListener(ctx.plugin(), ctx.get(ActiveEffects.class), ctx.get(ToolLoadout.class),
                ctx.get(WeaponCopies.class), ctx.get(Withering.class),
                ctx.get(Burning.class), radius));

        recipes(ctx);
    }

    /** Recipes from the doc; the grids are small decisions. */
    private static void recipes(RuneContext ctx) {
        RecipeBook book = ctx.get(RecipeBook.class);
        Job combat = ctx.get(JobRegistry.class).registry().get("combat");
        Ingredient plate = Ingredient.rune("abyssal_plate");
        Ingredient diamonds = Ingredient.vanilla(Material.DIAMOND_BLOCK);
        book.register(new CraftingRecipe("obsidian_blade", combat, 18, "obsidian_blade", 1,
                List.of("AWA", "D D"), Map.of(
                        'A', plate,
                        'W', Ingredient.rune("tempered_blade"),
                        'D', diamonds)));
        book.register(new CraftingRecipe("phantom_dagger", combat, 20, "phantom_dagger", 1,
                List.of("MAM", "DKD"), Map.of(
                        'M', Ingredient.vanilla(Material.PHANTOM_MEMBRANE),
                        'A', plate,
                        'K', Ingredient.rune("shadow_dagger"),
                        'D', diamonds)));
    }
}

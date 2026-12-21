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
import com.alfgoto.rune.gameplay.traits.TraitsModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Rare Combat weapons (docs/jobs/combat-archery.md, "Combat weapons"): Tempered Blade (Combat 11, +15% Attack
 * Speed), Blaze Sword (Combat 12, target burns 4 s) and Shadow Dagger (Combat 13, x2 damage from behind). All three
 * are Upgrades (the Runes carry over). Numbers: config {@code traits.tempered_blade}, {@code blaze_sword},
 * {@code shadow_dagger}.
 */
@AutoService(RuneModule.class)
public final class RareCombatWeaponsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CombatJobsModule.class,
                CombatWeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        var cfg = ctx.config();
        ActiveEffects effects = ctx.get(ActiveEffects.class);

        // Tempered Blade: the Attack Speed service applies the % to the main-hand weapon.
        double speed = cfg.traitNumber("tempered_blade", "attack_speed_percent");
        items.register(RuneItem.tool("tempered_blade", Rarity.RARE, ToolKind.SWORD, "tempered_blade",
                ToolSpec.DEFAULT
                        .withTrait("tempered_blade", 0, TraitBinding.always(AttackSpeed.EFFECT, speed))
                        .described("speed", speed)));

        // Blaze Sword: BlazeListener sets the target on fire.
        double seconds = cfg.traitNumber("blaze_sword", "seconds");
        items.register(RuneItem.tool("blaze_sword", Rarity.RARE, ToolKind.SWORD, "blaze_sword",
                ToolSpec.DEFAULT
                        .withTrait("blaze_sword", 0, TraitBinding.always(BlazeListener.BURN_SECONDS, seconds))
                        .described("seconds", seconds)));
        ctx.listen(new BlazeListener(effects, ctx.get(WeaponCopies.class)));

        // Shadow Dagger: BackstabListener multiplies the hit from behind.
        double extra = cfg.traitNumber("shadow_dagger", "backstab_percent");
        double angle = cfg.traitNumber("shadow_dagger", "behind_angle");
        items.register(RuneItem.tool("shadow_dagger", Rarity.RARE, ToolKind.DAGGER, "shadow_dagger",
                ToolSpec.DEFAULT
                        .withTrait("shadow_dagger", 0, TraitBinding.always(WeaponDamage.BACKSTAB, extra))
                        .described("multiplier", 1 + extra / 100.0)));
        // WeaponDamageListener applies backstab as a type-specific damage % (copy hits are skipped).

        recipes(ctx);
    }

    /** Recipes from the doc; the grids are small decisions. */
    private static void recipes(RuneContext ctx) {
        RecipeBook book = ctx.get(RecipeBook.class);
        Job combat = ctx.get(JobRegistry.class).registry().get("combat");
        Ingredient gem = Ingredient.rune("gem_setting");
        Ingredient diamond = Ingredient.vanilla(Material.DIAMOND);
        book.register(new CraftingRecipe("tempered_blade", combat, 11, "tempered_blade", 1,
                List.of("DD", "WG"), Map.of(
                        'D', diamond,
                        'W', Ingredient.rune("ironbound_sword"),
                        'G', gem)));
        book.register(new CraftingRecipe("blaze_sword", combat, 12, "blaze_sword", 1,
                List.of("RR", "WD", "G "), Map.of(
                        'R', Ingredient.vanilla(Material.BLAZE_ROD),
                        'W', Ingredient.rune("bone_sword"),
                        'D', diamond,
                        'G', gem)));
        book.register(new CraftingRecipe("shadow_dagger", combat, 13, "shadow_dagger", 1,
                List.of("II", "KD", "G "), Map.of(
                        'I', Ingredient.vanilla(Material.INK_SAC),
                        'K', Ingredient.rune("fang_dagger"),
                        'D', diamond,
                        'G', gem)));
    }
}

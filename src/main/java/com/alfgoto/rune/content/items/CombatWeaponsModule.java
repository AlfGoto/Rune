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
import com.alfgoto.rune.gameplay.traits.TraitsModule;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The first Combat weapons (docs/jobs/combat-archery.md, "Combat weapons"): Flint Sword (Combat 2), Bone Sword
 * (Combat 3) and Flint Knife (Combat 2). All Common. Damage and Attack Speed come from {@code ToolKind} and the
 * Rarity (config {@code tools.yml}); the Traits are built-in effects that the damage pipeline
 * ({@link WeaponDamage}) multiplies. Numbers: config {@code traits.flint_sword}, {@code traits.bone_sword}.
 */
@AutoService(RuneModule.class)
public final class CombatWeaponsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CombatJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        var cfg = ctx.config();

        double damage = cfg.traitNumber("flint_sword", "damage_percent");
        int durability = (int) cfg.traitNumber("flint_sword", "durability");
        items.register(RuneItem.tool("flint_sword", Rarity.COMMON, ToolKind.SWORD, "flint_sword",
                ToolSpec.DEFAULT.withDurability(durability)
                        .withTrait("flint_sword", 0, TraitBinding.always(WeaponDamage.DAMAGE, damage))
                        .described("damage", damage)));

        double smite = cfg.traitNumber("bone_sword", "smite_percent");
        items.register(RuneItem.tool("bone_sword", Rarity.COMMON, ToolKind.SWORD, "bone_sword",
                ToolSpec.DEFAULT
                        .withTrait("bone_sword", 0, TraitBinding.always(WeaponDamage.SMITE, smite))
                        .described("smite", smite)));

        // A dagger shares the sword's base material; the Flint Knife has no Trait (its move speed is
        // gameplay.weapons.DaggerSpeed). No texture yet (daggers are batch 2): it uses the vanilla placeholder model of test_dagger.
        items.register(RuneItem.tool("flint_knife", Rarity.COMMON, ToolKind.DAGGER, "flint_knife", ToolSpec.DEFAULT));

        recipes(ctx);
    }

    /** Recipes from the doc; the grids are small decisions. */
    private static void recipes(RuneContext ctx) {
        RecipeBook book = ctx.get(RecipeBook.class);
        Job combat = ctx.get(JobRegistry.class).registry().get("combat");
        Ingredient stick = Ingredient.vanilla(Material.STICK);
        Ingredient flint = Ingredient.vanilla(Material.FLINT);
        book.register(new CraftingRecipe("flint_sword", combat, 2, "flint_sword", 1,
                List.of("F", "F", "S"), Map.of('F', flint, 'S', stick)));
        book.register(new CraftingRecipe("bone_sword", combat, 3, "bone_sword", 1,
                List.of("B", "B", "S"), Map.of('B', Ingredient.vanilla(Material.BONE_BLOCK), 'S', stick)));
        book.register(new CraftingRecipe("flint_knife", combat, 2, "flint_knife", 1,
                List.of("F", "S"), Map.of('F', flint, 'S', stick)));
    }
}

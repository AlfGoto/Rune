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
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.gameplay.weapons.WitherModule;
import com.alfgoto.rune.gameplay.weapons.Withering;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The first Combat weapons (docs/jobs/combat-archery.md, "Combat weapons"): Flint Sword (Combat 2), Bone Sword
 * (Combat 3) and Flint Knife (Combat 2), all Common; Ironbound Sword (Combat 5) and Fang Dagger (Combat 7), both
 * Uncommon Upgrades of the Flint Sword and Flint Knife. Damage and Attack Speed come from {@code ToolKind} and the
 * Rarity (config {@code tools.yml}); the Traits are built-in effects that the damage pipeline
 * ({@link WeaponDamage}) multiplies. Numbers: config {@code traits.flint_sword}, {@code traits.bone_sword}.
 */
@AutoService(RuneModule.class)
public final class CombatWeaponsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CombatJobsModule.class,
                WitherModule.class, WeaponsModule.class);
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
        // gameplay.weapons.DaggerSpeed). Its model is rune:item/flint_knife.
        items.register(RuneItem.tool("flint_knife", Rarity.COMMON, ToolKind.DAGGER, "flint_knife", ToolSpec.DEFAULT));

        // Ironbound Sword: Uncommon, 500 durability, Capacity +2. No other Trait.
        int ironbound = (int) cfg.traitNumber("ironbound_sword", "durability");
        items.register(RuneItem.tool("ironbound_sword", Rarity.UNCOMMON, ToolKind.SWORD, "ironbound_sword",
                ToolSpec.DEFAULT.withDurability(ironbound)
                        .withTrait("ironbound_sword", 2)
                        .described("durability", ironbound)));

        // Fang Dagger: Uncommon. FANG_CHANCE % of hits wither (FangListener, through the Wither service).
        double chance = cfg.traitNumber("fang_dagger", "chance_percent");
        double percent = cfg.traitNumber("fang_dagger", "wither_percent");
        int seconds = (int) cfg.traitNumber("fang_dagger", "seconds");
        items.register(RuneItem.tool("fang_dagger", Rarity.UNCOMMON, ToolKind.DAGGER, "fang_dagger",
                ToolSpec.DEFAULT
                        .withTrait("fang_dagger", 0, TraitBinding.always(FangListener.FANG_CHANCE, chance))
                        .described("chance", chance)
                        .described("percent", percent)
                        .described("seconds", seconds)));
        ctx.listen(new FangListener(
                ctx.get(Withering.class), ctx.get(ActiveEffects.class), ctx.get(WeaponCopies.class), percent, seconds));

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
        // Upgrades (the Runes carry over). Grids are small decisions.
        Ingredient handle = Ingredient.rune("reinforced_handle");
        book.register(new CraftingRecipe("ironbound_sword", combat, 5, "ironbound_sword", 1,
                List.of("II", "WH"), Map.of(
                        'I', Ingredient.vanilla(Material.IRON_INGOT),
                        'W', Ingredient.rune("flint_sword"),
                        'H', handle)));
        book.register(new CraftingRecipe("fang_dagger", combat, 7, "fang_dagger", 1,
                List.of("EE", "KH"), Map.of(
                        'E', Ingredient.vanilla(Material.SPIDER_EYE),
                        'K', Ingredient.rune("flint_knife"),
                        'H', handle)));
    }
}

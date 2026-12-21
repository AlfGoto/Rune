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
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.Infinity;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The first Archery weapons (docs/jobs/combat-archery.md, "Archery weapons"): Hunter's Bow (Archery 2), Recurve Bow
 * (Archery 5, Upgrade) and Iron Crossbow (Archery 6, Upgrade of the vanilla crossbow). Damage and Attack Speed come
 * from {@code ToolKind} and the Rarity ({@code tools.yml}). The Traits are built-in effects: damage % and Infinity
 * stack with Runes through the normal pipelines. Numbers: config {@code traits.hunters_bow}, {@code recurve_bow},
 * {@code iron_crossbow}.
 */
@AutoService(RuneModule.class)
public final class ArcheryWeaponsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CombatJobsModule.class,
                WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        var cfg = ctx.config();

        double damage = cfg.traitNumber("hunters_bow", "damage_percent");
        double huntersInfinity = cfg.traitNumber("hunters_bow", "infinity_percent");
        items.register(RuneItem.tool("hunters_bow", Rarity.COMMON, ToolKind.BOW, "hunters_bow",
                ToolSpec.DEFAULT
                        .withTrait("hunters_bow", 0,
                                TraitBinding.always(WeaponDamage.DAMAGE, damage),
                                TraitBinding.always(Infinity.EFFECT, huntersInfinity))
                        .described("damage", damage)
                        .described("infinity", huntersInfinity)));

        double speed = cfg.traitNumber("recurve_bow", "attack_speed_percent");
        double recurveInfinity = cfg.traitNumber("recurve_bow", "infinity_percent");
        items.register(RuneItem.tool("recurve_bow", Rarity.UNCOMMON, ToolKind.BOW, "recurve_bow",
                ToolSpec.DEFAULT
                        .withTrait("recurve_bow", 0,
                                TraitBinding.always(AttackSpeed.EFFECT, speed),
                                TraitBinding.always(Infinity.EFFECT, recurveInfinity))
                        .described("speed", speed)
                        .described("infinity", recurveInfinity)));

        int durability = (int) cfg.traitNumber("iron_crossbow", "durability");
        items.register(RuneItem.tool("iron_crossbow", Rarity.UNCOMMON, ToolKind.CROSSBOW, "iron_crossbow",
                ToolSpec.DEFAULT.withDurability(durability)
                        .withTrait("iron_crossbow", 2)
                        .described("durability", durability)));

        recipes(ctx);
    }

    /** Recipes from the doc; the grids are small decisions. */
    private static void recipes(RuneContext ctx) {
        RecipeBook book = ctx.get(RecipeBook.class);
        Job archery = ctx.get(JobRegistry.class).registry().get("archery");
        Ingredient handle = Ingredient.rune("reinforced_handle");
        Ingredient iron = Ingredient.vanilla(Material.IRON_INGOT);
        book.register(new CraftingRecipe("hunters_bow", archery, 2, "hunters_bow", 1,
                List.of(" SX", "SFX", " SX"), Map.of(
                        'S', Ingredient.vanilla(Material.STICK),
                        'X', Ingredient.vanilla(Material.STRING),
                        'F', Ingredient.vanilla(Material.FLINT))));
        book.register(new CraftingRecipe("recurve_bow", archery, 5, "recurve_bow", 1,
                List.of("II", "BH"), Map.of('I', iron, 'B', Ingredient.rune("hunters_bow"), 'H', handle)));
        book.register(new CraftingRecipe("iron_crossbow", archery, 6, "iron_crossbow", 1,
                List.of("III", "CH "), Map.of(
                        'I', iron, 'C', Ingredient.vanilla(Material.CROSSBOW), 'H', handle)));
    }
}

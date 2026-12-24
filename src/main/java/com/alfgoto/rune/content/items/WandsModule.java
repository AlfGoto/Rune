package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.crafting.CoreCraftingModule;
import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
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
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.traits.TraitsModule;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The four craftable wands (docs/jobs/combat-archery.md, "Archery weapons"): Apprentice, Adept, Arcane, Archmage.
 * A right-click fires a {@link LaserShot} in the wand's Rarity colour ({@link WandListener}). Damage and Attack Speed
 * by Rarity are in {@code tools.yml}; the range (15 / 30 / 60 / 100) is the Trait's value, config
 * {@code traits.wand}. Archery 4 / 8 / 12 / 18, each wand an Upgrade of the one before (Runes carry over).
 */
@AutoService(RuneModule.class)
public final class WandsModule implements RuneModule {

    /** The Trait effect of a wand: its value is the laser range in blocks. */
    public static final String RANGE_EFFECT = "wand_laser";

    /** The id of the laser look of a wand of this Rarity (a preset in Visuals, in the Rarity colour). */
    public static String lookId(Rarity rarity) {
        return RANGE_EFFECT + "_" + rarity.id();
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                TraitsModule.class,
                CraftingModule.class,
                CoreCraftingModule.class,
                CombatJobsModule.class,
                TriggersModule.class,
                ActiveEffectsModule.class,
                WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        RecipeBook book = ctx.get(RecipeBook.class);
        var archery = ctx.get(JobRegistry.class).registry().get("archery");

        wand(items, config, "apprentice_wand", Rarity.COMMON);
        wand(items, config, "adept_wand", Rarity.UNCOMMON);
        wand(items, config, "arcane_wand", Rarity.RARE);
        wand(items, config, "archmage_wand", Rarity.EPIC);

        // Archery 4 / 8 / 12 / 18. Grids are small decisions (docs/jobs/combat-archery.md).
        book.register(new CraftingRecipe("apprentice_wand", archery, 4, "apprentice_wand", 1,
                List.of("  A", " S ", "B  "), Map.of(
                        'A', Ingredient.vanilla(Material.AMETHYST_SHARD),
                        'S', Ingredient.vanilla(Material.STICK),
                        'B', Ingredient.vanilla(Material.BLAZE_ROD))));
        book.register(new CraftingRecipe("adept_wand", archery, 8, "adept_wand", 1,
                List.of("AWA", " H "), Map.of(
                        'A', Ingredient.vanilla(Material.AMETHYST_SHARD),
                        'W', Ingredient.rune("apprentice_wand"),
                        'H', Ingredient.rune("reinforced_handle"))));
        book.register(new CraftingRecipe("arcane_wand", archery, 12, "arcane_wand", 1,
                List.of("DWD", " G "), Map.of(
                        'D', Ingredient.vanilla(Material.DIAMOND),
                        'W', Ingredient.rune("adept_wand"),
                        'G', Ingredient.rune("gem_setting"))));
        book.register(new CraftingRecipe("archmage_wand", archery, 18, "archmage_wand", 1,
                List.of("BPB", " W ", "BPB"), Map.of(
                        'B', Ingredient.vanilla(Material.DIAMOND_BLOCK),
                        'P', Ingredient.rune("abyssal_plate"),
                        'W', Ingredient.rune("arcane_wand"))));

        ctx.listen(new WandListener(
                items,
                ctx.get(ActiveEffects.class),
                ctx.get(CooldownService.class),
                ctx.get(LaserShot.class),
                config));
    }

    private static void wand(ItemRegistry items, RuneConfig config, String id, Rarity rarity) {
        double range = config.traitNumber("wand", "range_" + rarity.id());
        items.register(RuneItem.tool(id, rarity, ToolKind.WAND, id,
                ToolSpec.DEFAULT.withTrait(id, 0, TraitBinding.always(RANGE_EFFECT, range))
                        .described("range", range)));
    }
}

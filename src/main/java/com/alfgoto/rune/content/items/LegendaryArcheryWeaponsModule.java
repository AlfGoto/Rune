package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.crafting.CoreCraftingModule;
import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprint;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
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
import com.alfgoto.rune.gameplay.weapons.FlatArrows;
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
 * The Legendary Archery weapons (docs/jobs/combat-archery.md, "Archery weapons"), each unlocked by its Blueprint:
 * Skypiercer (Upgrade of the Storm Bow) and the Starfall Wand (Upgrade of the Archmage Wand). Their Traits are effects
 * other code already does: damage, Attack Speed and Infinity stack with Runes; the arrow speed
 * ({@link ArrowSpeedListener}), the lightning ({@link ArrowLightningListener}), the arrows that never fall
 * ({@link FlatArrows}) and the wand's laser ({@link WandListener}) read the effect. Numbers: config
 * {@code traits.skypiercer}, {@code traits.wand}. Blueprint sources: config {@code structure-loot}.
 */
@AutoService(RuneModule.class)
public final class LegendaryArcheryWeaponsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CoreCraftingModule.class,
                BlueprintsModule.class, CombatJobsModule.class, WeaponsModule.class, WandsModule.class,
                RareArcheryWeaponsModule.class, EpicArcheryWeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        var cfg = ctx.config();

        double damage = cfg.traitNumber("skypiercer", "damage_percent");
        double arrowSpeed = cfg.traitNumber("skypiercer", "arrow_speed_percent");
        double speed = cfg.traitNumber("skypiercer", "attack_speed_percent");
        double chance = cfg.traitNumber("skypiercer", "chance_percent");
        double infinity = cfg.traitNumber("skypiercer", "infinity_percent");
        items.register(RuneItem.tool("skypiercer", Rarity.LEGENDARY, ToolKind.BOW, "skypiercer",
                ToolSpec.DEFAULT
                        .withTrait("skypiercer", 0,
                                TraitBinding.always(WeaponDamage.DAMAGE, damage),
                                TraitBinding.always(AttackSpeed.EFFECT, speed),
                                TraitBinding.always(ArrowSpeedListener.EFFECT, arrowSpeed),
                                TraitBinding.always(FlatArrows.EFFECT, 1),
                                TraitBinding.always(ArrowLightningListener.EFFECT, chance),
                                TraitBinding.always(Infinity.EFFECT, infinity))
                        .described("chance", chance)));

        double range = cfg.traitNumber("wand", "range_" + Rarity.LEGENDARY.id());
        items.register(RuneItem.tool("starfall_wand", Rarity.LEGENDARY, ToolKind.WAND, "starfall_wand",
                ToolSpec.DEFAULT
                        .withTrait("starfall_wand", 0, TraitBinding.always(WandsModule.RANGE_EFFECT, range))
                        .described("range", range)));

        Job archery = ctx.get(JobRegistry.class).registry().get("archery");
        blueprint(ctx, archery, "skypiercer", "storm_bow");
        blueprint(ctx, archery, "starfall_wand", "archmage_wand");
    }

    /** Previous weapon + Legendary Core + 2 beacons + 2 netherite blocks; the grid is a small decision. */
    private static void blueprint(RuneContext ctx, Job job, String id, String previous) {
        ctx.get(RecipeBook.class)
                .register(CraftingRecipe.blueprint(
                        id,
                        job,
                        id,
                        1,
                        List.of("NBN", "LWB"),
                        Map.of(
                                'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                                'B', Ingredient.vanilla(Material.BEACON),
                                'L', Ingredient.rune("legendary_core"),
                                'W', Ingredient.rune(previous))));
        ctx.get(Blueprints.class).register(new Blueprint(id));
    }
}

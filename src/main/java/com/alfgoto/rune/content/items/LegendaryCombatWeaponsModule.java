package com.alfgoto.rune.content.items;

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
import com.alfgoto.rune.gameplay.durability.Unbreaking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.traits.TraitsModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * The Legendary Combat weapon (docs/jobs/combat-archery.md, "Combat weapons"): Kingsblade (Unbreaking 95% with no
 * slowness, +15% Attack Speed, x1.5 damage against mobs under 30% health). It is an Upgrade of the Obsidian Blade (the
 * Runes carry over) and needs its Blueprint (ominous Trial Vault, Combat 20+, config {@code structure-loot}). Numbers:
 * config {@code traits.kingsblade}.
 */
@AutoService(RuneModule.class)
public final class LegendaryCombatWeaponsModule implements RuneModule {

    static final String ID = "kingsblade";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, BlueprintsModule.class,
                CombatJobsModule.class, WeaponsModule.class, EpicCombatWeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var cfg = ctx.config();
        double unbreaking = cfg.traitNumber(ID, "unbreaking_percent");
        double speed = cfg.traitNumber(ID, "attack_speed_percent");
        double extra = cfg.traitNumber(ID, "execute_percent");
        double health = cfg.traitNumber(ID, "execute_health_percent");

        ctx.get(ItemRegistry.class).register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.SWORD, ID,
                ToolSpec.DEFAULT
                        .withTrait(ID, 0,
                                TraitBinding.always(Unbreaking.ID, unbreaking),
                                TraitBinding.always(AttackSpeed.EFFECT, speed),
                                TraitBinding.always(ExecuteListener.EXECUTE, extra))
                        .described("unbreaking", unbreaking)
                        .described("speed", speed)
                        .described("multiplier", 1 + extra / 100.0)
                        .described("health", health)));
        ctx.listen(new ExecuteListener(ctx.get(ActiveEffects.class), ctx.get(WeaponCopies.class), health));

        ctx.get(RecipeBook.class).register(CraftingRecipe.blueprint(ID,
                ctx.get(JobRegistry.class).registry().get("combat"), ID, 1,
                List.of("NBN", "LWB"), Map.of(
                        'N', Ingredient.vanilla(Material.NETHERITE_BLOCK),
                        'B', Ingredient.vanilla(Material.BEACON),
                        'L', Ingredient.rune("legendary_core"),
                        'W', Ingredient.rune("obsidian_blade"))));
        ctx.get(Blueprints.class).register(new Blueprint(ID));
    }
}

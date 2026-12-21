package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.foundations.displays.PrivateDisplaysModule;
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
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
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
 * The Rare Archery weapons (docs/jobs/combat-archery.md, "Archery weapons"): Longbow (Archery 11), Repeater
 * (Archery 13) and Scoped Bow (Archery 14). Stats come from {@code ToolKind} and the Rarity. The Traits are built-in
 * effects: damage, Attack Speed and Infinity stack with Runes; the arrow speed, the repeating bolts and the scope are
 * done by {@link ArrowSpeedListener}, {@link RepeaterListener} and {@link ScopeListener}. Numbers: config
 * {@code traits.longbow}, {@code traits.repeater}, {@code traits.scoped_bow}.
 */
@AutoService(RuneModule.class)
public final class RareArcheryWeaponsModule implements RuneModule {

    /** The Repeater's Trait effect: bolts per reload. A weapon copy reads it too (Allay Marksman). */
    public static final String BOLTS_EFFECT = "repeater_bolts";

    private ScopeListener scope;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, TraitsModule.class, CraftingModule.class, CombatJobsModule.class,
                WeaponsModule.class, ActiveEffectsModule.class, HeartbeatModule.class,
                PrivateDisplaysModule.class, ArcheryWeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        var cfg = ctx.config();

        double damage = cfg.traitNumber("longbow", "damage_percent");
        double arrowSpeed = cfg.traitNumber("longbow", "arrow_speed_percent");
        // A slowness: the config number is positive, the effect is negative.
        double speed = -cfg.traitNumber("longbow", "attack_speed_percent");
        double infinity = cfg.traitNumber("longbow", "infinity_percent");
        items.register(RuneItem.tool("longbow", Rarity.RARE, ToolKind.BOW, "longbow",
                ToolSpec.DEFAULT
                        .withTrait("longbow", 0,
                                TraitBinding.always(WeaponDamage.DAMAGE, damage),
                                TraitBinding.always(ArrowSpeedListener.EFFECT, arrowSpeed),
                                TraitBinding.always(AttackSpeed.EFFECT, speed),
                                TraitBinding.always(Infinity.EFFECT, infinity))
                        .described("damage", damage)
                        .described("arrow_speed", arrowSpeed)
                        .described("speed", speed)
                        .described("infinity", infinity)));
        ctx.listen(new ArrowSpeedListener(effects));

        double bolts = cfg.traitNumber("repeater", "bolts");
        items.register(RuneItem.tool("repeater", Rarity.RARE, ToolKind.CROSSBOW, "repeater",
                ToolSpec.DEFAULT
                        .withTrait("repeater", 0, TraitBinding.always(RepeaterListener.EFFECT, bolts))
                        .described("bolts", bolts)));
        ctx.listen(new RepeaterListener(ctx.plugin(), effects));

        double range = cfg.traitNumber("scoped_bow", "range");
        items.register(RuneItem.tool("scoped_bow", Rarity.RARE, ToolKind.BOW, "scoped_bow",
                ToolSpec.DEFAULT
                        .withTrait("scoped_bow", 0, TraitBinding.always(ScopeListener.EFFECT, range))
                        .described("range", range)));
        scope = new ScopeListener(ctx.plugin(), ctx.get(PrivateDisplays.class),
                cfg.traitNumber("scoped_bow", "zoom_slow_percent") / 100.0);
        ctx.listen(scope);
        ctx.get(Heartbeat.class).every(2, scope::tick);

        recipes(ctx);
    }

    @Override
    public void disable() {
        if (scope != null) {
            scope.clear();
        }
    }

    /** Recipes from the doc; the grids are small decisions. */
    private static void recipes(RuneContext ctx) {
        RecipeBook book = ctx.get(RecipeBook.class);
        Job archery = ctx.get(JobRegistry.class).registry().get("archery");
        Ingredient gem = Ingredient.rune("gem_setting");
        Ingredient diamond = Ingredient.vanilla(Material.DIAMOND);
        book.register(new CraftingRecipe("longbow", archery, 11, "longbow", 1,
                List.of("DD", "BG"), Map.of('D', diamond, 'B', Ingredient.rune("recurve_bow"), 'G', gem)));
        book.register(new CraftingRecipe("repeater", archery, 13, "repeater", 1,
                List.of("RRD", "CG "), Map.of(
                        'R', Ingredient.vanilla(Material.REDSTONE_BLOCK), 'D', diamond,
                        'C', Ingredient.rune("iron_crossbow"), 'G', gem)));
        book.register(new CraftingRecipe("scoped_bow", archery, 14, "scoped_bow", 1,
                List.of("XXX", "LSG"), Map.of(
                        'X', Ingredient.vanilla(Material.STRING), 'L', Ingredient.rune("echo_lens"),
                        'S', Ingredient.vanilla(Material.SPYGLASS), 'G', gem)));
    }
}

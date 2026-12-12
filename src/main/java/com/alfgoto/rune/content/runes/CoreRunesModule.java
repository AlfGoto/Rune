package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Cooldowns;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;

/** Registers the core Runes into the RuneRegistry. For now only the test Rune. */
@AutoService(RuneModule.class)
public final class CoreRunesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        // The test Rune's effect does nothing: it only gives the Rune something to be built on.
        Effect<RuneBlockBreakEvent> effect = ctx.get(EffectRegistry.class)
                .register(Effect.builder("test_rune", EffectTriggers.BLOCK_BREAK).does(context -> {}));
        // Uses the test model of the resource pack (assets/rune/items/test_rune.json).
        ctx.get(RuneRegistry.class)
                .register(new Rune(
                        new RuneItem("test_rune", Rarity.RARE, Material.PAPER, "test_rune"),
                        effect.with(5, 5, 4),
                        Set.of(Fit.PLAYER, Fit.PICKAXE)));
        // The test Active Rune does nothing but start its cooldown (10 s, 2 s less per Rank), so the Active
        // Slots and the action bar can be tested: /rune debug install test_active_rune, then right-click.
        Effect<RuneClickEvent> active = ctx.get(EffectRegistry.class)
                .register(Effect.builder("test_active_rune", EffectTriggers.CLICK).does(context -> {}));
        ctx.get(RuneRegistry.class)
                .register(Rune.active(
                        new RuneItem("test_active_rune", Rarity.RARE, Material.PAPER, "test_rune"),
                        active.with(1, 1, 3),
                        Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL),
                        null,
                        RankValues.of(10, -2, 3)));

        // Drop-changing Runes (docs/jobs/mining.md). Numbers come from config.yml ("runes"). Model: assets/rune/items/<id>.json
        // (docs/art-direction.md, "Runes").
        // Hoes take every digger Rune but Silk Touch (docs/jobs/farming.md: nothing to change on crops).
        Set<Fit> diggers = Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL);
        Set<Fit> diggersAndHoes = Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE);
        configuredRune(ctx, "fortune", Rarity.UNCOMMON, diggersAndHoes);
        configuredRune(ctx, "smelt", Rarity.RARE, diggersAndHoes);
        configuredRune(ctx, "silk_touch", Rarity.EPIC, diggers);

        // Tool Runes (docs/jobs/mining.md): Unbreaking is done by gameplay.durability, Magnet by gameplay.drops and
        // Cache Hunter by gameplay.caches. Each only names its value here.
        configuredRune(ctx, "unbreaking", Rarity.COMMON, diggersAndHoes);
        configuredRune(ctx, "magnet", Rarity.UNCOMMON, diggersAndHoes);
        configuredRune(ctx, "cache_hunter", Rarity.RARE, diggersAndHoes);

        // Recharge: shorter cooldowns for the active skills of its tool (gameplay.runes.Cooldowns). Its effect id
        // is cooldown_reduction, so a Trait can add to it later.
        configuredRune(ctx, Cooldowns.EFFECT_ID, "recharge", Rarity.COMMON, diggers);

        // Ore Runes (docs/jobs/mining.md), pickaxe only. Ore Sense is shown by visuals.reveal.OreSenseListener
        // and Ore Bloom is done by OreBloomListener.
        configuredRune(ctx, "ore_sense", Rarity.UNCOMMON, Set.of(Fit.PICKAXE), "radius", "seconds");
        configuredRune(ctx, "ore_bloom", Rarity.EPIC, Set.of(Fit.PICKAXE));
    }

    /**
     * Registers a Rune whose effect id is its id, with base, growth and Max Rank read from config ("runes").
     * A missing number logs an error and the Rune is not registered.
     */
    private static void configuredRune(
            RuneContext ctx, String id, Rarity rarity, Set<Fit> fits, String... descriptionConfigKeys) {
        configuredRune(ctx, id, id, rarity, fits, descriptionConfigKeys);
    }

    /** Same, for a Rune whose effect id differs from its id: config is {@code runes.<id>}. */
    private static void configuredRune(
            RuneContext ctx,
            String effectId,
            String id,
            Rarity rarity,
            Set<Fit> fits,
            String... descriptionConfigKeys) {
        var config = ctx.config();
        var base = config.runeNumber(id, "base");
        var perRank = config.runeNumber(id, "per-rank");
        var maxRank = config.runeNumber(id, "max-rank");
        if (base.isEmpty() || perRank.isEmpty() || maxRank.isEmpty()) {
            ctx.logger().severe("Config 'runes." + id + "' needs base, per-rank and max-rank numbers. Rune '" + id
                    + "' is not registered.");
            return;
        }
        Effect<RuneBlockBreakEvent> effect = ctx.get(EffectRegistry.class)
                .register(Effect.builder(effectId, EffectTriggers.BLOCK_BREAK)
                        // The drops are changed by gameplay.drops; this Effect only names the value.
                        .does(context -> {}));
        int max = (int) Math.max(1, maxRank.getAsDouble());
        Rune rune = new Rune(
                new RuneItem(id, rarity, Material.PAPER, id),
                effect.with(base.getAsDouble(), perRank.getAsDouble(), max),
                fits);
        // Extra numbers the description uses (a radius, a duration), read from the same config section.
        for (String key : descriptionConfigKeys) {
            var number = config.runeNumber(id, key);
            if (number.isEmpty()) {
                ctx.logger().severe("Config 'runes." + id + "." + key + "' is missing: the description of '" + id
                        + "' cannot show it.");
                continue;
            }
            rune.withDescriptionValue(key, RankValues.of(number.getAsDouble(), 0));
        }
        ctx.get(RuneRegistry.class).register(rune);
    }
}

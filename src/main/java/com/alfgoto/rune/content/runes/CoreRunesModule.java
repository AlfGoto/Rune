package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectAction;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Cooldowns;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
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
        Effect<RuneBlockBreakEvent> effect = ctx.get(EffectRegistry.class).register(Effect.named("test_rune"));
        // Uses the test model of the resource pack (assets/rune/items/test_rune.json).
        ctx.get(RuneRegistry.class)
                .register(new Rune(
                        new RuneItem("test_rune", Rarity.RARE, Material.PAPER, "test_rune"),
                        effect.with(5, 5, 4),
                        Set.of(Fit.PLAYER, Fit.PICKAXE)));
        // The test Active Rune does nothing but start its cooldown (10 s, 2 s less per Rank), so the Active
        // Slots and the action bar can be tested: /rune debug install test_active_rune, then right-click.
        Effect<RuneClickEvent> active = ctx.get(EffectRegistry.class)
                .register(Effect.builder("test_active_rune", EffectTriggers.CLICK).does(EffectAction.nothing()));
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
        rune(ctx, "fortune", Rarity.UNCOMMON, diggersAndHoes);
        rune(ctx, "smelt", Rarity.RARE, diggersAndHoes);
        rune(ctx, "silk_touch", Rarity.EPIC, diggers);

        // Tool Runes (docs/jobs/mining.md): Unbreaking is done by gameplay.durability, Magnet by gameplay.drops and
        // Cache Hunter by gameplay.caches. Each only names its value here.
        rune(ctx, "unbreaking", Rarity.COMMON, diggersAndHoes);
        rune(ctx, "magnet", Rarity.UNCOMMON, diggersAndHoes);
        rune(ctx, "cache_hunter", Rarity.RARE, diggersAndHoes);

        // Recharge: shorter cooldowns for the active skills of its tool (gameplay.runes.Cooldowns). Its effect id
        // is cooldown_reduction, so a Trait can add to it later.
        RuneSpec.configured(ctx, "recharge")
                .effectId(Cooldowns.EFFECT_ID)
                .rarity(Rarity.COMMON)
                .fits(diggers)
                .register();

        // Ore Runes (docs/jobs/mining.md), pickaxe only. Ore Sense is shown by visuals.reveal.OreSenseListener
        // and Ore Bloom is done by OreBloomListener.
        RuneSpec.configured(ctx, "ore_sense")
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.PICKAXE))
                .describe("radius", "seconds")
                .register();
        rune(ctx, "ore_bloom", Rarity.EPIC, Set.of(Fit.PICKAXE));
    }

    private static void rune(RuneContext ctx, String id, Rarity rarity, Set<Fit> fits) {
        RuneSpec.configured(ctx, id).rarity(rarity).fits(fits).register();
    }
}

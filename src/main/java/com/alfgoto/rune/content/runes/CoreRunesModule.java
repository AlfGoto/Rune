package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectAction;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Cooldowns;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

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
        // Both test Runes use the test model of the resource pack (assets/rune/items/test_rune.json).
        RuneSpec.configured(ctx, "test_rune")
                .values(RankValues.of(5, 5, 4))
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.PLAYER, Fit.PICKAXE))
                .register();
        // The test Active Rune does nothing but start its cooldown (10 s, 2 s less per Rank), so the Active
        // Slots and the action bar can be tested: /rune debug install test_active_rune, then right-click.
        RuneSpec.configured(ctx, "test_active_rune")
                .model("test_rune")
                .values(RankValues.of(1, 1, 3))
                .cooldown(RankValues.of(10, -2, 3))
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.BOW_LIKE, Fit.FISHING_ROD))
                .active(() -> Effect.builder("test_active_rune", EffectTriggers.CLICK).does(EffectAction.nothing()))
                .register();

        // The test Allay Rune (D36): hidden, no effect, fits the player. It only makes the Allay appear.
        RuneSpec.configured(ctx, "test_allay")
                .model("test_rune")
                .values(RankValues.of(1, 1, 1))
                .rarity(Rarity.COMMON)
                .fits(Set.of(Fit.PLAYER))
                .look(RuneLook.ALLAY)
                .register();

        // Drop-changing Runes (docs/jobs/mining.md). Numbers come from config.yml ("runes"). Model: assets/rune/items/<id>.json
        // (docs/art-direction.md, "Runes").
        // Hoes take every digger Rune but Silk Touch (docs/jobs/farming.md: nothing to change on crops).
        Set<Fit> diggers = Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL);
        Set<Fit> diggersAndHoes = Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE);
        rune(ctx, "fortune", Rarity.UNCOMMON, diggersAndHoes);
        // Smelt and Magnet also work on mob loot (gameplay.combat.KillLootListener).
        Set<Fit> toolsAndWeapons =
                Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE, Fit.SWORD_LIKE, Fit.BOW_LIKE);
        rune(ctx, "smelt", Rarity.RARE, toolsAndWeapons);
        rune(ctx, "silk_touch", Rarity.EPIC, diggers);

        // Tool Runes (docs/jobs/mining.md): Unbreaking is done by gameplay.durability, Magnet by gameplay.drops and
        // Cache Hunter by gameplay.caches. Each only names its value here.
        // Unbreaking fits everything that wears: every tool, weapon, rod and armor piece.
        rune(ctx, "unbreaking", Rarity.UNCOMMON, Fit.GEAR);
        // Wanted on every tool and weapon: Capacity Cost 1.
        RuneSpec.configured(ctx, "magnet")
                .rarity(Rarity.UNCOMMON)
                .fits(toolsAndWeapons)
                .capacityCost(1)
                .register();
        // A kill gives Caches too, a catch never does: weapons yes, rods no.
        rune(ctx, "cache_hunter", Rarity.RARE, toolsAndWeapons);

        // Recharge (D5): a Player Rune. It shortens the cooldown of every Active Rune on every tool and of every
        // click Trait (gameplay.runes.CooldownService reads it from the player). Its effect id is
        // cooldown_reduction, so a Trait can add to it later.
        RuneSpec.configured(ctx, "recharge")
                .effectId(Cooldowns.EFFECT_ID)
                .rarity(Rarity.COMMON)
                .fits(Set.of(Fit.PLAYER))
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

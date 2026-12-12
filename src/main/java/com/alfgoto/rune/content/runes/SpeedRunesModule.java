package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.config.SpeedRuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import com.alfgoto.rune.gameplay.effects.RankValues;
import org.bukkit.Material;

/**
 * The mining speed Runes of docs/jobs/mining.md: Efficiency and Deepstride.
 */
@AutoService(RuneModule.class)
public final class SpeedRunesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, SpeedModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneRegistry runes = ctx.get(RuneRegistry.class);
        EffectRegistry effects = ctx.get(EffectRegistry.class);
        SpeedBonuses speed = ctx.get(SpeedBonuses.class);
        SpeedRuneConfig config = ctx.config().speedRunes();

        // Efficiency: on any block.
        speed.register("efficiency", (player, block) -> true);
        register(
                runes,
                effects,
                "efficiency",
                Rarity.COMMON,
                config.efficiencyPerRank(),
                config.efficiencyMaxRank(),
                Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE));

        deepstride(ctx, runes, effects, speed);
    }

    /**
     * Deepstride (docs/jobs/mining.md): faster mining below a depth line. The Rune's value is the line: Rank 1
     * works below Y 0 and each Rank moves the line up by {@code runes.deepstride.per-rank} (16). No Max Rank.
     * Each installed Deepstride adds {@code runes.deepstride.speed} percent while the player is below its line.
     */
    private static void deepstride(RuneContext ctx, RuneRegistry runes, EffectRegistry effects, SpeedBonuses speed) {
        var config = ctx.config();
        var base = config.runeNumber("deepstride", "base");
        var perRank = config.runeNumber("deepstride", "per-rank");
        var percent = config.runeNumber("deepstride", "speed");
        if (base.isEmpty() || perRank.isEmpty() || percent.isEmpty() || percent.getAsDouble() <= 0) {
            ctx.logger()
                    .severe("Config 'runes.deepstride' needs base, per-rank and speed (above 0) numbers. "
                            + "Rune 'deepstride' is not registered.");
            return;
        }
        double bonus = percent.getAsDouble();
        speed.registerByValue("deepstride", (player, block, line) -> player.getLocation().getY() < line ? bonus : 0);
        Effect<RuneBlockBreakEvent> effect =
                effects.register(Effect.builder("deepstride", EffectTriggers.BLOCK_BREAK).does(context -> {}));
        runes.register(new Rune(
                        new RuneItem("deepstride", Rarity.UNCOMMON, Material.PAPER, "deepstride"),
                        effect.with(base.getAsDouble(), perRank.getAsDouble()),
                        Set.of(Fit.PICKAXE))
                .withDescriptionValue("speed", RankValues.of(bonus, 0)));
    }

    private static void register(
            RuneRegistry runes,
            EffectRegistry effects,
            String id,
            Rarity rarity,
            double perRank,
            int maxRank,
            Set<Fit> fits) {
        // The speed is applied by SpeedListener, so the Effect itself does nothing.
        Effect<RuneBlockBreakEvent> effect =
                effects.register(Effect.builder(id, EffectTriggers.BLOCK_BREAK).does(context -> {}));
        // Model: assets/rune/items/<id>.json, layered with the Rank (docs/art-direction.md, "Runes").
        runes.register(new Rune(
                new RuneItem(id, rarity, Material.PAPER, id),
                effect.with(perRank, perRank, maxRank),
                fits));
    }
}

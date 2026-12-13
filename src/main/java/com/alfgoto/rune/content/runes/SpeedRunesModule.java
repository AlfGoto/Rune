package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.config.SpeedRuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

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
        SpeedBonuses speed = ctx.get(SpeedBonuses.class);
        SpeedRuneConfig config = ctx.config().speedRunes();

        // Efficiency: on any block. Its numbers live under runes.speed, so the values are given, not read.
        speed.register("efficiency", (player, block) -> true);
        RuneSpec.configured(ctx, "efficiency")
                .values(RankValues.of(
                        config.efficiencyPerRank(), config.efficiencyPerRank(), config.efficiencyMaxRank()))
                .rarity(Rarity.COMMON)
                .fits(Set.of(Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE))
                .register();

        deepstride(ctx, speed);
    }

    /**
     * Deepstride (docs/jobs/mining.md): faster mining below a depth line. The Rune's value is the line: Rank 1
     * works below Y 0 and each Rank moves the line up by {@code runes.deepstride.per-rank} (16). No Max Rank.
     * Each installed Deepstride adds {@code runes.deepstride.speed} percent while the player is below its line.
     */
    private static void deepstride(RuneContext ctx, SpeedBonuses speed) {
        // Config sanity check: a zero or negative speed would slow miners, so the Rune is not registered.
        var percent = ctx.config().runeNumber("deepstride", "speed");
        if (percent.isEmpty() || percent.getAsDouble() <= 0) {
            ctx.logger()
                    .severe("Config 'runes.deepstride.speed' must be a number above 0. "
                            + "Rune 'deepstride' is not registered.");
            return;
        }
        var rune = RuneSpec.configured(ctx, "deepstride")
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.PICKAXE))
                .maxRankOptional()
                .describe("speed")
                .register();
        if (rune.isPresent()) {
            double bonus = ctx.config().runeNumber("deepstride", "speed").getAsDouble();
            speed.registerByValue("deepstride", (player, block, line) -> player.getLocation().getY() < line ? bonus : 0);
        }
    }
}

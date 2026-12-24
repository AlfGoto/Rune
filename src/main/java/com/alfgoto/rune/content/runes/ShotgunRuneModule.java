package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.Shotgun;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Shotgun Rune (docs/cursed-runes/shotgun.md): Cursed, wands only. It only gives its Rank; the beams are made by
 * {@code content.items.WandBeams}. Numbers: config, "runes.shotgun".
 */
@AutoService(RuneModule.class)
public final class ShotgunRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Shotgun.Numbers numbers = Shotgun.Numbers.of(ctx.config());
        RuneSpec.configured(ctx, Shotgun.EFFECT)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.WAND))
                .valueIsRank(3)
                .require("beams", "beams-per-rank", "range-cut", "range-cut-per-rank", "cone-degrees",
                        "cone-degrees-per-rank", "max-beams")
                .describe("beams", numbers::beamsAt)
                .describe("range", numbers::rangeCutAt)
                .describe("cone", numbers::coneAt)
                .register();
    }
}

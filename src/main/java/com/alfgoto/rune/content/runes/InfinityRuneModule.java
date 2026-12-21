package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.Infinity;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Infinity (docs/jobs/combat-archery.md): Rare, bow-like, passive. +25% chance per Rank that a shot keeps its arrow,
 * Max Rank 4. Numbers: config {@code runes.infinity}. The work is in {@code gameplay.weapons.InfinityListener}.
 */
@AutoService(RuneModule.class)
public final class InfinityRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, Infinity.EFFECT)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.BOW_LIKE))
                .register();
    }
}

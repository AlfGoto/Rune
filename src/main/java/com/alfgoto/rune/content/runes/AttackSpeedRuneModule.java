package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Attack Speed Rune (docs/jobs/combat-archery.md, Q5 / Q26 / Q27): Common, +10% per Rank, no Max Rank, fits both
 * weapon families. The model that applies it is {@link AttackSpeed}.
 */
@AutoService(RuneModule.class)
public final class AttackSpeedRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, AttackSpeed.EFFECT)
                .rarity(Rarity.COMMON)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE))
                .maxRankOptional()
                .register();
    }
}

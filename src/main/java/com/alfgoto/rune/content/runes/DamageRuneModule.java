package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Damage (docs/jobs/combat-archery.md, Q3/Q4): Common, +20% damage per Rank, no Max Rank, one Rune for both weapon
 * families. It only gives the value; {@code gameplay.weapons.WeaponDamage} multiplies it into hits and shots.
 * Numbers: config {@code runes.damage}.
 */
@AutoService(RuneModule.class)
public final class DamageRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, WeaponDamage.DAMAGE)
                .maxRankOptional()
                .rarity(Rarity.COMMON)
                .fits(Set.of(Fit.SWORD_LIKE, Fit.BOW_LIKE))
                .register();
    }
}

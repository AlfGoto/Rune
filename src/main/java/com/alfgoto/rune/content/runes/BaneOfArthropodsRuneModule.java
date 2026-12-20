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
 * Bane of Arthropods (docs/jobs/combat-archery.md, Q28): sword-like only, Common, +20% damage per Rank against
 * arthropods, no Max Rank. It only gives the value; {@code gameplay.weapons.WeaponDamage} multiplies it into melee
 * hits against arthropods. Numbers: config {@code runes.bane_of_arthropods}.
 */
@AutoService(RuneModule.class)
public final class BaneOfArthropodsRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, WeaponDamage.BANE_OF_ARTHROPODS)
                .maxRankOptional()
                .rarity(Rarity.COMMON)
                .fits(Set.of(Fit.SWORD_LIKE))
                .register();
    }
}

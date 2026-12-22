package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Frost Walker armor Rune (D18): Epic, boots, Rank = Frost Walker level. Done by {@link FrostWalkerListener}
 * (D46: no enchantment on items). Numbers: config, "runes.frost_walker".
 */
@AutoService(RuneModule.class)
public final class FrostWalkerModule implements RuneModule {

    public static final String ID = "frost_walker";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.BOOTS))
                .job(AgilityJobModule.AGILITY)
                .require("base-radius")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ctx.listen(new FrostWalkerListener(
                ctx.get(ActiveEffects.class),
                (int) ctx.config().runeNumber(ID, "base-radius").orElseThrow()));
    }
}

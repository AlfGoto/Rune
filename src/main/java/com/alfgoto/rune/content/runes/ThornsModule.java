package com.alfgoto.rune.content.runes;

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
 * The Thorns armor Rune (D18): Rare, any armor piece, Rank = Thorns level. Done by {@link ThornsListener} (D46: no
 * enchantment on items). Numbers: config.yml, "runes.thorns".
 */
@AutoService(RuneModule.class)
public final class ThornsModule implements RuneModule {

    public static final String ID = "thorns";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.HELMET, Fit.CHESTPLATE, Fit.LEGGINGS, Fit.BOOTS))
                .require("chance-per-level", "min-damage", "max-damage")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ctx.listen(new ThornsListener(
                ctx.get(ActiveEffects.class),
                config.runeNumber(ID, "chance-per-level").orElseThrow(),
                (int) config.runeNumber(ID, "min-damage").orElseThrow(),
                (int) config.runeNumber(ID, "max-damage").orElseThrow()));
    }
}

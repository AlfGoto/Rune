package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.bloodprice.BloodPrice;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Activations;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Blood Price Rune (Cursed, on the player): Active Runes of tools and weapons have no cooldown, one click costs
 * hearts. The rule is in {@link BloodPrice}, hooked into {@link Activations}. Numbers: config, "runes.blood_price".
 */
@AutoService(RuneModule.class)
public final class BloodPriceModule implements RuneModule {

    static final String ID = "blood_price";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.PLAYER))
                .valueIsRank(1)
                .require("hearts", "gap-seconds")
                .describe("hearts", rank -> config.runeNumber(ID, "hearts").orElseThrow())
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ActiveEffects active = ctx.get(ActiveEffects.class);
        BloodPrice price = new BloodPrice(
                player -> active.total(player, ID) > 0,
                config.runeNumber(ID, "hearts").orElseThrow() * 2,
                config.runeNumber(ID, "gap-seconds").orElseThrow(),
                ctx.get(CooldownService.class));
        ctx.get(Activations.class).priceWith(price);
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;

/**
 * Barrage, a Cursed Rune for bows, crossbows and wands (docs/cursed-runes.md): +2 / +4 / +6 shots at once, and a
 * curse of -35 / -55 / -70% Attack Speed. The shots are the existing Multishot effect (added to it, so everything that
 * works with Multishot works with Barrage); the curse is an {@link AttackSpeed#CURSE} source, applied last and
 * multiplying. Numbers: config {@code runes.barrage}.
 */
@AutoService(RuneModule.class)
public final class BarrageModule implements RuneModule {

    static final String ID = "barrage";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double base = config.runeNumber(ID, "base").orElse(0);
        double perRank = config.runeNumber(ID, "per-rank").orElse(1);
        double[] prices = new double[] {
            config.runeNumber(ID, "price-1").orElse(0),
            config.runeNumber(ID, "price-2").orElse(0),
            config.runeNumber(ID, "price-3").orElse(0)
        };
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(Fit.BOW_LIKE))
                .require("price-1", "price-2", "price-3")
                .describe("price", rank -> price(prices, rank))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ActiveEffects active = ctx.get(ActiveEffects.class);
        active.addLive((player, item, installed) -> {
            double shots = Stacking.total(ID, installed);
            if (shots <= 0) {
                return List.of();
            }
            int rank = (int) Math.round((shots - base) / perRank) + 1;
            return List.of(
                    new Stacking.Source(Multishot.EFFECT, shots),
                    new Stacking.Source(AttackSpeed.CURSE, price(prices, rank)));
        });
    }

    /** The Attack Speed malus (%) at {@code rank}: the last price for any Rank above the third. */
    static double price(double[] prices, int rank) {
        return prices[Math.max(0, Math.min(prices.length, rank) - 1)];
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Zap armor Rune (D19): Rare, any armor piece, Rank = damage. Each piece zaps on its own, 5 ticks apart
 * (an exception to Stacking). Numbers: config.yml, "runes.zap". The look is the {@code zap} preset in Visuals.
 */
@AutoService(RuneModule.class)
public final class ZapModule implements RuneModule {

    public static final String ID = "zap";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.HELMET, Fit.CHESTPLATE, Fit.LEGGINGS, Fit.BOOTS))
                .require("range", "damage-per-rank")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        double damagePerRank = config.runeNumber(ID, "damage-per-rank").orElseThrow();
        // The description shows the damage of one zap at the Rank (Rank x damage-per-rank).
        registered.get().withDescriptionValue("damage", rank -> rank * damagePerRank);
        var zap = new ZapEffect(config.runeNumber(ID, "range").orElseThrow(), damagePerRank);
        var heartbeat = ctx.get(Heartbeat.class);
        for (var slot : ActiveEffects.ARMOR_SLOTS) {
            heartbeat.every(
                    ZapEffect.CYCLE_TICKS, ZapEffect.phase(slot), (player, effects) -> zap.zap(player, effects, slot));
        }
    }
}

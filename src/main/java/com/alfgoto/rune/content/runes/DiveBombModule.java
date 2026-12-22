package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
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
 * Dive Bomb (docs/jobs/agility.md): Epic, helmet, no Max Rank. Numbers: {@code runes.dive_bomb}.
 */
@AutoService(RuneModule.class)
public final class DiveBombModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        String id = DiveBombListener.ID;
        var registered = RuneSpec.configured(ctx, id)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.HELMET))
                .job(AgilityJobModule.AGILITY)
                .maxRankOptional()
                .require("min-speed", "radius", "radius-per-rank", "max-radius")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        var config = ctx.config();
        double base = config.runeNumber(id, "base").orElseThrow();
        double perRank = config.runeNumber(id, "per-rank").orElseThrow();
        var rules = new DiveBombRules(
                base,
                perRank,
                config.runeNumber(id, "min-speed").orElseThrow(),
                config.runeNumber(id, "radius").orElseThrow(),
                config.runeNumber(id, "radius-per-rank").orElseThrow(),
                config.runeNumber(id, "max-radius").orElseThrow());
        // The description shows the radius at the Rank (it stops growing at max-radius).
        registered.get().withDescriptionValue("radius", rank -> rules.radius(base + perRank * (rank - 1)));
        ActiveEffects active = ctx.get(ActiveEffects.class);
        var listener = new DiveBombListener(player -> active.total(player, id), rules);
        ctx.listen(listener);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> listener.tick(player));
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.input.KeyReaderModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Activations;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Charged Jump (docs/jobs/agility.md): Rare, leggings, no Max Rank. Numbers: {@code runes.charged_jump} (value =
 * blocks gained per {@code step-seconds} of charge). It has no Job yet, like Ground Slam.
 */
@AutoService(RuneModule.class)
public final class ChargedJumpModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class,
                KeyReaderModule.class,
                EchoModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        String id = ChargedJumpListener.ID;
        var registered = RuneSpec.configured(ctx, id)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.LEGGINGS))
                .maxRankOptional()
                .ownButton()
                .require("step-seconds")
                .describe("seconds", rank -> ctx.config().runeNumber(id, "step-seconds").orElseThrow())
                .register();
        if (registered.isEmpty()) {
            return;
        }
        double stepSeconds = ctx.config().runeNumber(id, "step-seconds").orElseThrow();
        var rules = new ChargedJumpRules((int) Math.max(1, Math.round(stepSeconds * 20)));
        ActiveEffects active = ctx.get(ActiveEffects.class);
        var listener = new ChargedJumpListener(player -> active.total(player, id), rules, ctx.get(Activations.class));
        ctx.listen(listener);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> listener.tick(player));
    }
}

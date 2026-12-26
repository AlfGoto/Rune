package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.playerrunes.Launches;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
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
 * Take-off (docs/jobs/agility.md): Common, chestplate, no Max Rank. Numbers: {@code runes.take_off} (value = launch
 * height in blocks). It has no Job until the Agility Runes get one, like Dive Bomb.
 */
@AutoService(RuneModule.class)
public final class TakeOffModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                ActiveEffectsModule.class,
                HeartbeatModule.class,
                PlayerRunesModule.class,
                EchoModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        String id = TakeOffListener.ID;
        var registered = RuneSpec.configured(ctx, id)
                .rarity(Rarity.COMMON)
                .fits(Set.of(Fit.CHESTPLATE))
                .maxRankOptional()
                .ownButton()
                .require("speed")
                .register();
        if (registered.isEmpty()) {
            return;
        }
        ActiveEffects active = ctx.get(ActiveEffects.class);
        var listener = new TakeOffListener(
                player -> active.total(player, id),
                ctx.config().runeNumber(id, "speed").orElseThrow(),
                player -> active.total(player, ElytraWings.ID) > 0,
                ctx.get(Launches.class),
                ctx.get(Activations.class));
        ctx.listen(listener);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> listener.tick(player));
    }
}

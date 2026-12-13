package com.alfgoto.rune.gameplay.allay;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The {@link AllayService}: one Allay per player while an Allay Rune is active (D36). */
@AutoService(RuneModule.class)
public final class AllayModule implements RuneModule {

    private AllayService service;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ActiveEffectsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.plugin().getConfig();
        service = ctx.provide(
                AllayService.class,
                new AllayService(
                        ctx.plugin(),
                        ctx.get(ActiveEffects.class),
                        ctx.get(RuneRegistry.class),
                        config.getDouble("allay.max-distance"),
                        config.getDouble("allay.follow-distance"),
                        config.getDouble("allay.speed"),
                        config.getDouble("allay.arrive-distance"),
                        config.getInt("allay.action-timeout-beats")));
        // A leftover from a crash or a plugin reload is removed before anything spawns.
        service.removeAll();
        ctx.listen(new AllayListener(service));
        ctx.get(Heartbeat.class).every(2, (player, effects) -> service.follow(player));
    }

    @Override
    public void disable() {
        if (service != null) {
            service.removeAll();
        }
    }
}

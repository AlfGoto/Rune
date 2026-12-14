package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The {@link Heartbeat} service and its single Bukkit task (audit F9). */
@AutoService(RuneModule.class)
public final class HeartbeatModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var server = ctx.plugin().getServer();
        Heartbeat heartbeat =
                ctx.provide(Heartbeat.class, new Heartbeat(server::getOnlinePlayers, ctx.get(ActiveEffects.class)));
        // The "ready again" cue: end finished cooldowns 4 times a second (CooldownReadyEvent).
        // Registered here, not in RunesModule: ActiveEffectsModule depends on RunesModule, so RunesModule
        // cannot depend on this module.
        CooldownService cooldowns = ctx.get(CooldownService.class);
        heartbeat.every(5, (player, effects) -> cooldowns.sweep(player));
        server.getScheduler().runTaskTimer(ctx.plugin(), heartbeat::tick, 1L, 1L);
    }
}

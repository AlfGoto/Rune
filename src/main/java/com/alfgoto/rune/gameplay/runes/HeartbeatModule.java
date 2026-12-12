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
        server.getScheduler().runTaskTimer(ctx.plugin(), heartbeat::tick, 1L, 1L);
    }
}

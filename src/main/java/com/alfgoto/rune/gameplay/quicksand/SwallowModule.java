package com.alfgoto.rune.gameplay.quicksand;

import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.foundations.displays.PrivateDisplaysModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** Provides {@link Swallows}: one server beat for every swallowed mob, and every mob given back at the stop. */
@AutoService(RuneModule.class)
public final class SwallowModule implements RuneModule {

    private @Nullable Swallows swallows;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(HeartbeatModule.class, PrivateDisplaysModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Swallows service = new Swallows(new SandCircle(ctx.get(PrivateDisplays.class)));
        swallows = service;
        ctx.provide(Swallows.class, service);
        ctx.listen(new SwallowListener(service));
        ctx.get(Heartbeat.class).server(1, service::tick);
        // Chunks already loaded before the plugin (spawn, a reload) get no load event.
        ctx.plugin().getServer().getWorlds()
                .forEach(world -> world.getLivingEntities().forEach(service::release));
    }

    @Override
    public void disable() {
        if (swallows != null) {
            swallows.releaseAll();
        }
    }
}

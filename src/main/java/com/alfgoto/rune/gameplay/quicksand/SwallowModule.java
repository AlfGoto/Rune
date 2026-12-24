package com.alfgoto.rune.gameplay.quicksand;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Location;
import org.jspecify.annotations.Nullable;

/** Provides {@link Swallows}: one server beat for every swallowed mob, and every mob given back at the stop. */
@AutoService(RuneModule.class)
public final class SwallowModule implements RuneModule {

    private @Nullable Swallows swallows;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Swallows service = new Swallows(SwallowModule::noSand);
        swallows = service;
        ctx.provide(Swallows.class, service);
        ctx.listen(new SwallowListener(service));
        ctx.get(Heartbeat.class).server(1, service::tick);
        // Chunks already loaded before the plugin (spawn, a reload) get no load event.
        ctx.plugin().getServer().getWorlds()
                .forEach(world -> world.getLivingEntities().forEach(service::release));
    }

    private static Swallows.SandShow.Shown noSand(Location center, int radius) {
        return new Swallows.SandShow.Shown() {
            @Override
            public void turn(int age) {}

            @Override
            public void remove() {}
        };
    }

    @Override
    public void disable() {
        if (swallows != null) {
            swallows.releaseAll();
        }
    }
}

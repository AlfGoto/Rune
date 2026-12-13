package com.alfgoto.rune.visuals.relicparticles;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Starts the Relic particle task (config {@code visuals.relic-particles}): one Heartbeat subscription.
 * With {@code enabled: false} nothing is subscribed, so no Relic shows particles (applies after /reload or restart).
 */
@AutoService(RuneModule.class)
public final class RelicParticlesModule implements RuneModule {

    public static final String ENABLED = "visuals.relic-particles.enabled";
    public static final String INTERVAL_TICKS = "visuals.relic-particles.interval-ticks";
    static final int DEFAULT_INTERVAL = 10;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ConfigurationSection config = ctx.plugin().getConfig();
        if (!config.getBoolean(ENABLED, true)) {
            return;
        }
        int interval = (int) Math.max(1, config.getLong(INTERVAL_TICKS, DEFAULT_INTERVAL));
        var particles = new RelicParticles(ctx.get(ItemRegistry.class));
        ctx.get(Heartbeat.class).every(interval, (player, effects) -> particles.pulse(player));
    }
}

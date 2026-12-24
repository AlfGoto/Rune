package com.alfgoto.rune.gameplay.bearers;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.danger.DangerLevel;
import com.alfgoto.rune.gameplay.danger.DangerModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.google.auto.service.AutoService;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.jspecify.annotations.Nullable;

/** The {@link RuneBearers} service: config {@code rune-bearers.*}, listener, one shared beat and the test command. */
@AutoService(RuneModule.class)
public final class RuneBearersModule implements RuneModule {

    private @Nullable RuneBearers bearers;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(DangerModule.class, RunesModule.class, HeartbeatModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneBearers service = new RuneBearers(
                settings(ctx.plugin().getConfig()),
                ctx.get(DangerLevel.class),
                ctx.get(RuneRegistry.class),
                new AttributeLayers(ctx.plugin()),
                new Random());
        this.bearers = ctx.provide(RuneBearers.class, service);
        ctx.listen(new BearerListener(service));
        ctx.debug(new BearerDebug(service));
        ctx.get(Heartbeat.class).every(1, (player, effects) -> service.beat(Bukkit.getCurrentTick()));
        // Bearers already loaded before the plugin started.
        Bukkit.getWorlds().forEach(world -> world.getEntities().forEach(service::load));
    }

    @Override
    public void disable() {
        if (bearers != null) {
            bearers.unloadAll();
        }
    }

    static BearerSettings settings(FileConfiguration config) {
        return new BearerSettings(
                Map.of(
                        DangerLevel.Dimension.OVERWORLD, config.getDouble("rune-bearers.min-level.overworld"),
                        DangerLevel.Dimension.NETHER, config.getDouble("rune-bearers.min-level.nether"),
                        DangerLevel.Dimension.END, config.getDouble("rune-bearers.min-level.end")),
                config.getDouble("rune-bearers.chance"),
                config.getDouble("rune-bearers.chance-per-level"),
                config.getDouble("rune-bearers.max-chance"),
                config.getDouble("rune-bearers.rank-step"),
                config.getInt("rune-bearers.max-rank"),
                config.getDouble("rune-bearers.spacing"),
                config.getDouble("rune-bearers.health"),
                config.getDouble("rune-bearers.scale"),
                new HashSet<>(config.getStringList("rune-bearers.never")));
    }
}

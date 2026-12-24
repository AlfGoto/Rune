package com.alfgoto.rune.content.bearers;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.bearers.RuneBearers;
import com.alfgoto.rune.gameplay.bearers.RuneBearersModule;
import com.google.auto.service.AutoService;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.configuration.file.FileConfiguration;

/** Zap for Rune Bearers. Numbers: config {@code zap-bearer}. */
@AutoService(RuneModule.class)
public final class ZapBearerModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RuneBearersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.get(RuneBearers.class).add(new ZapBearer(settings(ctx.plugin().getConfig())));
    }

    static ZapBearer.Settings settings(FileConfiguration config) {
        return new ZapBearer.Settings(
                config.getDouble("zap-bearer.range"),
                config.getInt("zap-bearer.period-ticks"),
                config.getDouble("zap-bearer.damage-per-rank"),
                new HashSet<>(config.getStringList("zap-bearer.cannot-carry")),
                new HashSet<>(config.getStringList("zap-bearer.angry-only")));
    }
}

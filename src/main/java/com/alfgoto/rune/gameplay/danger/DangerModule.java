package com.alfgoto.rune.gameplay.danger;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.places.BukkitWorldProbe;
import com.google.auto.service.AutoService;
import org.bukkit.configuration.file.FileConfiguration;

/** Danger Level service and {@code /rune danger}. */
@AutoService(RuneModule.class)
public final class DangerModule implements RuneModule {

    @Override
    public void enable(RuneContext ctx) {
        FileConfiguration config = ctx.plugin().getConfig();
        DangerSettings settings = new DangerSettings(
                config.getDouble("danger.blocks-per-level"),
                config.getDouble("danger.curve.overworld"),
                config.getDouble("danger.curve.nether"),
                config.getDouble("danger.curve.end"),
                config.getDouble("danger.night-bonus"),
                config.getInt("danger.underground-sky-light"),
                config.getDouble("danger.base.overworld"),
                config.getDouble("danger.base.nether"),
                config.getDouble("danger.base.end"));
        DangerLevel danger = ctx.provide(DangerLevel.class, new DangerLevel(settings, new BukkitWorldProbe()));
        ctx.subcommand(new DangerSubcommand(danger));
    }
}

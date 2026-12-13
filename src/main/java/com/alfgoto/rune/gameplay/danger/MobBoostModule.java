package com.alfgoto.rune.gameplay.danger;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.configuration.file.FileConfiguration;

/** Mob stats grow with the Danger Level (D32): one listener on {@code CreatureSpawnEvent}. */
@AutoService(RuneModule.class)
public final class MobBoostModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(DangerModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FileConfiguration config = ctx.plugin().getConfig();
        MobStats.Settings settings = new MobStats.Settings(
                config.getDouble("danger.mob-stats.health-per-level"),
                config.getDouble("danger.mob-stats.damage-per-level"),
                config.getDouble("danger.mob-stats.speed-per-level"),
                config.getDouble("danger.mob-stats.max-speed"));
        ctx.listen(new MobBoostListener(ctx.get(DangerLevel.class), new AttributeLayers(ctx.plugin()), settings));
    }
}

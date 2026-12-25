package com.alfgoto.rune.content.bearers;

import com.alfgoto.rune.content.runes.BladeOrbitModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.bearers.RuneBearers;
import com.alfgoto.rune.gameplay.bearers.RuneBearersModule;
import com.alfgoto.rune.gameplay.weapons.BladeOrbits;
import com.google.auto.service.AutoService;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

/** Blade Orbit for Rune Bearers. Numbers: config {@code blade-orbit-bearer}. */
@AutoService(RuneModule.class)
public final class BladeOrbitBearerModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RuneBearersModule.class, BladeOrbitModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ctx.get(RuneBearers.class)
                .add(new BladeOrbitBearer(settings(ctx.plugin().getConfig()), ctx.get(BladeOrbits.class)));
    }

    static BladeOrbitBearer.Settings settings(FileConfiguration config) {
        Material sword = Material.matchMaterial(config.getString("blade-orbit-bearer.sword", "iron_sword"));
        return new BladeOrbitBearer.Settings(
                config.getInt("blade-orbit-bearer.base-swords"),
                config.getDouble("blade-orbit-bearer.damage"),
                sword == null ? Material.IRON_SWORD : sword,
                new HashSet<>(config.getStringList("blade-orbit-bearer.angry-only")));
    }
}

package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.storage.PlayerStorage;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Bukkit;
import org.bukkit.World;

/** Wires the {@link CurseLock}: the guard that keeps a Cursed Rune installed, timed by the main world. */
@AutoService(RuneModule.class)
public final class CurseLockModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        CurseLock lock = new CurseLock(
                ctx.plugin(),
                ctx.get(PlayerStorage.class),
                () -> {
                    World main = Bukkit.getWorlds().get(0);
                    return new CurseLock.Time(main.getFullTime(), main.getGameTime());
                },
                ctx.plugin().getConfig().getLong("curse-lock.ticks"));
        ctx.get(LoadoutGuards.class).register(lock);
        ctx.listen(lock);
    }
}

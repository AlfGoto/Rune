package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** The {@link BiteSpeed} service (empty: content fills it), on every tick. */
@AutoService(RuneModule.class)
public final class BiteSpeedModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(HeartbeatModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        BiteSpeed bites = ctx.provide(BiteSpeed.class, new BiteSpeed());
        ctx.get(Heartbeat.class).every(1, (player, effects) -> bites.beat(player));
        ctx.listen(new Listener() {
            @EventHandler
            public void onQuit(PlayerQuitEvent event) {
                bites.forget(event.getPlayer().getUniqueId());
            }
        });
    }
}

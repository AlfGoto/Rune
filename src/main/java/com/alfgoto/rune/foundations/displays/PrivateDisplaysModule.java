package com.alfgoto.rune.foundations.displays;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.google.auto.service.AutoService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.ChunkUnloadEvent;

/** Shares {@link PrivateDisplays} and cleans it on quit, chunk unload and plugin stop. */
@AutoService(RuneModule.class)
public final class PrivateDisplaysModule implements RuneModule {

    private PrivateDisplays displays;

    @Override
    public void enable(RuneContext ctx) {
        displays = ctx.provide(PrivateDisplays.class, new PrivateDisplays(ctx.plugin()));
        ctx.listen(new CleanupListener(displays));
    }

    @Override
    public void disable() {
        if (displays != null) {
            displays.clearAll();
        }
    }

    record CleanupListener(PrivateDisplays displays) implements Listener {
        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            displays.clear(event.getPlayer().getUniqueId());
        }

        @EventHandler
        public void onChunkUnload(ChunkUnloadEvent event) {
            displays.clearChunk(event.getChunk());
        }
    }
}

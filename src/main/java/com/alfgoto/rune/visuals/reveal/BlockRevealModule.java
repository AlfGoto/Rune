package com.alfgoto.rune.visuals.reveal;

import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.foundations.displays.PrivateDisplaysModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** Wires Block Reveal: shares it as a service, clears it on quit and on disable, adds {@code /rune debug reveal}. */
@AutoService(RuneModule.class)
public final class BlockRevealModule implements RuneModule {

    private BlockReveal reveal;

    @Override
    public void enable(RuneContext ctx) {
        reveal = ctx.provide(BlockReveal.class, new BlockReveal(ctx.plugin(), ctx.get(PrivateDisplays.class)));
        ctx.listen(new QuitListener(reveal));
        ctx.listen(new BreakListener(reveal));
        ctx.listen(new OreRevealListener(reveal));
        ctx.debug(new RevealDebug(reveal));
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(PrivateDisplaysModule.class);
    }

    @Override
    public void disable() {
        if (reveal != null) {
            reveal.clearAll();
        }
    }

    /** Any real break (any player, Veinminer, Blast Mine, explosion...) removes that block's outline. */
    record BreakListener(BlockReveal reveal) implements Listener {
        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onBreak(BlockBreakEvent event) {
            reveal.forget(event.getBlock());
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onBlockExplode(BlockExplodeEvent event) {
            event.blockList().forEach(reveal::forget);
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onEntityExplode(EntityExplodeEvent event) {
            event.blockList().forEach(reveal::forget);
        }
    }

    private record QuitListener(BlockReveal reveal) implements Listener {
        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            reveal.clear(event.getPlayer().getUniqueId());
        }
    }
}

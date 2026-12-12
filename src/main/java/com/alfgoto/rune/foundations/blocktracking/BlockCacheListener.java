package com.alfgoto.rune.foundations.blocktracking;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldSaveEvent;

/** Writes the Block Tracking cache back to the chunk data: on chunk unload and world save. */
final class BlockCacheListener implements Listener {

    private final PdcBlockTracker tracker;

    BlockCacheListener(PdcBlockTracker tracker) {
        this.tracker = tracker;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkUnload(ChunkUnloadEvent event) {
        tracker.unload(event.getChunk());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldSave(WorldSaveEvent event) {
        tracker.flush(event.getWorld());
    }
}

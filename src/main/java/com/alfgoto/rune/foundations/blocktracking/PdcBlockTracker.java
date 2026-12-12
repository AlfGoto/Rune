package com.alfgoto.rune.foundations.blocktracking;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Chunk;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Stores tags in the chunk's PersistentDataContainer: one long array per tag,
 * each long is a chunk-local position. Survives restarts.
 *
 * <p>Reads and writes go through an in-memory set per chunk and tag, loaded from the PDC the first time a chunk is
 * touched. Changes are written back to the PDC only when a chunk is flushed (chunk unload, world save, plugin stop;
 * see {@link BlockCacheListener}). The PDC format is unchanged.
 */
public final class PdcBlockTracker implements BlockTracker {

    private final String namespace;
    private final Map<ChunkId, Cached> cache = new HashMap<>();

    private record ChunkId(UUID world, int x, int z) {
        static ChunkId of(Chunk chunk) {
            return new ChunkId(chunk.getWorld().getUID(), chunk.getX(), chunk.getZ());
        }
    }

    /** The in-memory tags of one chunk. */
    private static final class Cached {
        final Chunk chunk;
        final Map<BlockTag, Set<Long>> tags = new EnumMap<>(BlockTag.class);
        boolean dirty;

        Cached(Chunk chunk) {
            this.chunk = chunk;
        }
    }

    public PdcBlockTracker(String namespace) {
        this.namespace = namespace;
    }

    private NamespacedKey key(BlockTag tag) {
        return new NamespacedKey(namespace, "block_tag_" + tag.id());
    }

    /** Chunk-local position: height above the world minimum, then x, then z. */
    static long pack(Block block) {
        long y = block.getY() - block.getWorld().getMinHeight();
        return (y << 8) | ((long) (block.getX() & 15) << 4) | (block.getZ() & 15);
    }

    private Cached cached(Block block) {
        Chunk chunk = block.getChunk();
        return cache.computeIfAbsent(ChunkId.of(chunk), id -> load(chunk));
    }

    private Cached load(Chunk chunk) {
        Cached cached = new Cached(chunk);
        PersistentDataContainer pdc = chunk.getPersistentDataContainer();
        for (BlockTag tag : BlockTag.values()) {
            long[] positions = pdc.get(key(tag), PersistentDataType.LONG_ARRAY);
            if (positions != null && positions.length > 0) {
                Set<Long> set = new HashSet<>(Math.max(16, positions.length * 2));
                for (long position : positions) {
                    set.add(position);
                }
                cached.tags.put(tag, set);
            }
        }
        return cached;
    }

    private void write(Cached cached) {
        PersistentDataContainer pdc = cached.chunk.getPersistentDataContainer();
        for (BlockTag tag : BlockTag.values()) {
            Set<Long> set = cached.tags.get(tag);
            if (set == null || set.isEmpty()) {
                pdc.remove(key(tag));
            } else {
                pdc.set(key(tag), PersistentDataType.LONG_ARRAY, set.stream().mapToLong(Long::longValue).toArray());
            }
        }
        cached.dirty = false;
    }

    @Override
    public boolean has(Block block, BlockTag tag) {
        Set<Long> set = cached(block).tags.get(tag);
        return set != null && set.contains(pack(block));
    }

    @Override
    public Set<BlockTag> tags(Block block) {
        Cached cached = cached(block);
        long packed = pack(block);
        Set<BlockTag> found = EnumSet.noneOf(BlockTag.class);
        cached.tags.forEach((tag, set) -> {
            if (set.contains(packed)) {
                found.add(tag);
            }
        });
        return found;
    }

    @Override
    public void add(Block block, BlockTag tag) {
        Cached cached = cached(block);
        if (cached.tags.computeIfAbsent(tag, t -> new HashSet<>()).add(pack(block))) {
            cached.dirty = true;
        }
    }

    @Override
    public void remove(Block block, BlockTag tag) {
        Cached cached = cached(block);
        Set<Long> set = cached.tags.get(tag);
        if (set != null && set.remove(pack(block))) {
            cached.dirty = true;
            if (set.isEmpty()) {
                cached.tags.remove(tag);
            }
        }
    }

    /** Writes this chunk's changes to its PDC and drops it from memory. Call on chunk unload. */
    public void unload(Chunk chunk) {
        Cached cached = cache.remove(ChunkId.of(chunk));
        if (cached != null && cached.dirty) {
            write(cached);
        }
    }

    /** Writes every changed chunk to its PDC and keeps the cache. Call on plugin stop. */
    public void flush() {
        for (Cached cached : cache.values()) {
            if (cached.dirty) {
                write(cached);
            }
        }
    }

    /** Writes the changed chunks of one world and keeps the cache. Call on world save. */
    public void flush(World world) {
        UUID id = world.getUID();
        for (Map.Entry<ChunkId, Cached> entry : cache.entrySet()) {
            if (entry.getKey().world().equals(id) && entry.getValue().dirty) {
                write(entry.getValue());
            }
        }
    }
}

package com.alfgoto.rune.foundations.customblocks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Note;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.NoteBlock;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Every {@link CustomBlock}, and which one sits at a position (ADR 0006). Content registers the blocks; Gameplay
 * reads them (Job XP, drops, mining speed); Visuals draw them. Main thread only.
 *
 * <p>A solid is known from its block data alone (its reserved note). A crop is a vanilla crop plus a tag: one long
 * array of chunk-local positions per crop id in the chunk's PersistentDataContainer, like Block Tracking.
 */
public final class CustomBlocks {

    private final String namespace;
    private final Map<String, CustomBlock> byId = new LinkedHashMap<>();
    private final Map<Integer, CustomBlock> byNote = new LinkedHashMap<>();

    public CustomBlocks(String namespace) {
        this.namespace = namespace;
    }

    /** Adds a Custom Block. Ids and notes are unique. */
    public CustomBlock register(CustomBlock block) {
        if (byId.containsKey(block.id())) {
            throw new IllegalStateException("Custom Block '" + block.id() + "' is registered twice");
        }
        if (block.isSolid() && byNote.containsKey(block.note())) {
            throw new IllegalStateException("Note " + block.note() + " is already used by Custom Block '"
                    + byNote.get(block.note()).id() + "'");
        }
        byId.put(block.id(), block);
        if (block.isSolid()) {
            byNote.put(block.note(), block);
        }
        return block;
    }

    public Optional<CustomBlock> find(String id) {
        return Optional.ofNullable(byId.get(id));
    }

    /** Every Custom Block, in registration order. Read it when you use it, not at enable time. */
    public Collection<CustomBlock> all() {
        return Collections.unmodifiableCollection(byId.values());
    }

    /** The solid Custom Block this block data shows, if any (works on a past block state too). */
    public Optional<CustomBlock> solid(BlockData data) {
        OptionalInt note = ReservedNotes.of(data);
        return note.isPresent() ? Optional.ofNullable(byNote.get(note.getAsInt())) : Optional.empty();
    }

    /** The Custom Block at this position, if any. A crop tag on a block that is no longer that crop is ignored. */
    public Optional<CustomBlock> at(Block block) {
        Material type = block.getType();
        if (type == Material.NOTE_BLOCK) {
            return solid(block.getBlockData());
        }
        for (CustomBlock custom : byId.values()) {
            if (custom.isCrop() && custom.crop() == type && has(block, custom)) {
                return Optional.of(custom);
            }
        }
        return Optional.empty();
    }

    /** The block data that shows a solid Custom Block. */
    public static BlockData data(CustomBlock solid) {
        if (!solid.isSolid()) {
            throw new IllegalArgumentException("Only a solid Custom Block has its own block data: " + solid.id());
        }
        NoteBlock data = (NoteBlock) Bukkit.createBlockData(Material.NOTE_BLOCK);
        data.setNote(new Note(solid.note()));
        return data;
    }

    /**
     * Puts {@code custom} at {@code block}: a solid becomes its note block; a crop becomes its vanilla crop at the
     * first stage, tagged.
     */
    public void place(Block block, CustomBlock custom) {
        clear(block);
        if (custom.isSolid()) {
            block.setBlockData(data(custom), false);
            return;
        }
        block.setType(custom.crop(), false);
        mark(block, custom);
    }

    /** Tags {@code block} as the crop {@code custom}. Does not change the block itself. */
    public void mark(Block block, CustomBlock custom) {
        if (!custom.isCrop()) {
            return;
        }
        PersistentDataContainer pdc = pdc(block);
        NamespacedKey key = key(custom);
        long[] positions = pdc.get(key, PersistentDataType.LONG_ARRAY);
        long packed = pack(block);
        if (positions == null) {
            pdc.set(key, PersistentDataType.LONG_ARRAY, new long[] {packed});
            return;
        }
        for (long position : positions) {
            if (position == packed) {
                return;
            }
        }
        long[] grown = Arrays.copyOf(positions, positions.length + 1);
        grown[positions.length] = packed;
        pdc.set(key, PersistentDataType.LONG_ARRAY, grown);
    }

    /** True when {@code type} is the vanilla crop of a Custom crop (only those blocks can carry a crop tag). */
    public boolean isCropType(Material type) {
        for (CustomBlock custom : byId.values()) {
            if (custom.isCrop() && custom.crop() == type) {
                return true;
            }
        }
        return false;
    }

    /** Removes every crop tag at this position. A solid needs no clearing: breaking it removes it. */
    public void clear(Block block) {
        PersistentDataContainer pdc = null;
        long packed = pack(block);
        for (CustomBlock custom : byId.values()) {
            if (!custom.isCrop()) {
                continue;
            }
            if (pdc == null) {
                pdc = pdc(block);
            }
            NamespacedKey key = key(custom);
            long[] positions = pdc.get(key, PersistentDataType.LONG_ARRAY);
            if (positions == null) {
                continue;
            }
            long[] kept = Arrays.stream(positions).filter(p -> p != packed).toArray();
            if (kept.length == positions.length) {
                continue;
            }
            if (kept.length == 0) {
                pdc.remove(key);
            } else {
                pdc.set(key, PersistentDataType.LONG_ARRAY, kept);
            }
        }
    }

    /** The blocks of this chunk tagged as the crop {@code custom} that are still that crop. */
    public List<Block> crops(Chunk chunk, CustomBlock custom) {
        List<Block> result = new ArrayList<>();
        if (!custom.isCrop()) {
            return result;
        }
        long[] positions = chunk.getPersistentDataContainer().get(key(custom), PersistentDataType.LONG_ARRAY);
        if (positions == null) {
            return result;
        }
        int minY = chunk.getWorld().getMinHeight();
        for (long position : positions) {
            Block block = chunk.getBlock((int) ((position >> 4) & 15), (int) (position >> 8) + minY,
                    (int) (position & 15));
            if (block.getType() == custom.crop()) {
                result.add(block);
            }
        }
        return result;
    }

    private boolean has(Block block, CustomBlock custom) {
        long[] positions = pdc(block).get(key(custom), PersistentDataType.LONG_ARRAY);
        if (positions == null) {
            return false;
        }
        long packed = pack(block);
        for (long position : positions) {
            if (position == packed) {
                return true;
            }
        }
        return false;
    }

    private NamespacedKey key(CustomBlock custom) {
        return new NamespacedKey(namespace, "custom_block_" + custom.id());
    }

    /** Chunk-local position: height above the world minimum, then x, then z (same packing as Block Tracking). */
    static long pack(Block block) {
        long y = block.getY() - block.getWorld().getMinHeight();
        return (y << 8) | ((long) (block.getX() & 15) << 4) | (block.getZ() & 15);
    }

    private static PersistentDataContainer pdc(Block block) {
        return block.getChunk().getPersistentDataContainer();
    }
}

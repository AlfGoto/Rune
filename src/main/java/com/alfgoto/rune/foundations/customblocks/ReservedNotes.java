package com.alfgoto.rune.foundations.customblocks;

import java.util.OptionalInt;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.NoteBlock;

/**
 * The note block notes kept for solid Custom Blocks (ADR 0006): the 5 highest, 20 to 24. A vanilla note block only
 * uses 0 to 19 (tuning wraps from 19 back to 0), so any note block on 20-24 is a Custom Block. Only the note
 * counts: the instrument and the powered flag can change (block below, redstone) without changing the block.
 */
public final class ReservedNotes {

    /** First reserved note. */
    public static final int FIRST = 20;

    /** Last reserved note (the highest note a note block has). */
    public static final int LAST = 24;

    /** The highest note a player can tune a vanilla note block to. */
    public static final int LAST_VANILLA = FIRST - 1;

    private ReservedNotes() {}

    public static boolean isReserved(int note) {
        return note >= FIRST && note <= LAST;
    }

    /** The reserved note of this block data, or empty when it is not a note block on a reserved note. */
    public static OptionalInt of(BlockData data) {
        if (data.getMaterial() != Material.NOTE_BLOCK || !(data instanceof NoteBlock noteBlock)) {
            return OptionalInt.empty();
        }
        int note = noteBlock.getNote().getId();
        return isReserved(note) ? OptionalInt.of(note) : OptionalInt.empty();
    }

    public static boolean isReserved(BlockData data) {
        return of(data).isPresent();
    }
}

package com.alfgoto.rune.gameplay.detection;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.block.Block;

/** Finds ores around a block (what an ore is: {@link StoneFamily#isOre}). */
public final class OreScan {

    private OreScan() {}

    /** Ores in a cube of {@code radius} blocks around {@code center}. */
    public static List<Block> find(Block center, int radius) {
        List<Block> ores = new ArrayList<>();
        for (Shapes.Offset offset : Shapes.cube(radius, Shapes.NO_CAP)) {
            Block block = offset.of(center);
            if (StoneFamily.isOre(block)) {
                ores.add(block);
            }
        }
        return ores;
    }

    /**
     * One slice of a spread-out scan: checks {@code offsets[from, to)} around {@code center} and adds the ores to
     * {@code into}. Skips blocks in unloaded chunks (never loads one) and ores that fail {@code accept} (for
     * example placed ores). Call it again with the next range, so no tick scans thousands of blocks (D43).
     */
    public static void findSlice(
            Block center,
            List<Shapes.Offset> offsets,
            int from,
            int to,
            Predicate<Block> accept,
            List<Block> into) {
        var world = center.getWorld();
        for (int i = from; i < Math.min(to, offsets.size()); i++) {
            Block block = offsets.get(i).of(center);
            if (world.isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)
                    && StoneFamily.isOre(block)
                    && accept.test(block)) {
                into.add(block);
            }
        }
    }
}

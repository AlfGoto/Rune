package com.alfgoto.rune.gameplay.detection;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import java.util.ArrayList;
import java.util.List;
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
}

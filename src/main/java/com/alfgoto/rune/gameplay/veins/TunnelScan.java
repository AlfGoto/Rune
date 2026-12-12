package com.alfgoto.rune.gameplay.veins;

import com.alfgoto.rune.foundations.area.Shapes;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

/** Finds the blocks of a tunnel: the 3x3 square around a block, facing the side the player mined. */
public final class TunnelScan {

    private TunnelScan() {}

    /**
     * The up to 8 blocks around {@code origin} in the plane of {@code face} (the side of the block that was mined,
     * so the tunnel goes into the wall) that {@code accept} says yes to. {@code origin} is not in the result.
     * A face that is not one of the 6 sides gives nothing.
     */
    public static List<Block> square(Block origin, BlockFace face, Predicate<Block> accept) {
        return square(origin, face, 1, accept);
    }

    /**
     * Like {@link #square(Block, BlockFace, Predicate)} for a square that reaches {@code radius} blocks from
     * {@code origin} on each side: radius 1 is 3x3 (8 blocks), radius 2 is 5x5 (24 blocks).
     */
    public static List<Block> square(Block origin, BlockFace face, int radius, Predicate<Block> accept) {
        List<Block> found = new ArrayList<>();
        if (!face.isCartesian() || radius < 1) {
            return found;
        }
        // Shapes.square is flat in x/z (a = x, b = z). Turn it into the plane of the face.
        for (Shapes.Offset flat : Shapes.square(radius, Shapes.NO_CAP)) {
            int a = flat.x();
            int b = flat.z();
            if (a == 0 && b == 0) {
                continue;
            }
            int dx = face.getModX() != 0 ? 0 : a;
            int dy = face.getModY() != 0 ? 0 : (face.getModX() != 0 ? a : b);
            int dz = face.getModZ() != 0 ? 0 : b;
            Block block = origin.getRelative(dx, dy, dz);
            if (accept.test(block)) {
                found.add(block);
            }
        }
        return found;
    }
}

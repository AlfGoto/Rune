package com.alfgoto.rune.content.runes;

import java.util.ArrayList;
import java.util.List;

/**
 * The shape of the Tunnel Rune per Rank (docs/jobs/excavation.md), in the plane of the dug face. Each cell is
 * {@code {right, up}} from the dug block, seen by the player facing the wall. The dug block itself is not listed.
 * <ul>
 *   <li>Rank 1, 1×2: the block above.</li>
 *   <li>Rank 2, 2×2: the block above, the block to the right, and the one above that.</li>
 *   <li>Rank 3, 3×3: the 8 blocks around.</li>
 * </ul>
 */
final class TunnelShape {

    private TunnelShape() {}

    /** Width of the tunnel at {@code rank}: 1, 2, 3. */
    static int width(int rank) {
        return Math.max(1, Math.min(3, rank));
    }

    /** Height of the tunnel at {@code rank}: 2, 2, 3. */
    static int height(int rank) {
        return width(rank) == 3 ? 3 : 2;
    }

    static List<int[]> cells(int rank) {
        boolean full = width(rank) == 3;
        int from = full ? -1 : 0;
        int rightTo = full ? 1 : width(rank) - 1;
        List<int[]> cells = new ArrayList<>();
        for (int right = from; right <= rightTo; right++) {
            for (int up = from; up <= 1; up++) {
                if (right != 0 || up != 0) {
                    cells.add(new int[] {right, up});
                }
            }
        }
        return cells;
    }
}

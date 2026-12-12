package com.alfgoto.rune.foundations.area;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.block.Block;

/**
 * Area shapes as block offsets from a center. Pure geometry (Foundations, no game rule). Every shape includes the
 * center {@code (0,0,0)} except {@link #line} and {@link #cone}, which start one block away. Every shape takes a
 * {@code cap}: the most offsets returned. When the cap cuts the list, the nearest offsets are kept, nearest first
 * (ties: x, then y, then z). When it does not cut (for example {@link #NO_CAP}), the list is not sorted: it is in
 * x, then y/z loop order, so sort it yourself if you need nearest first.
 */
public final class Shapes {

    /** A cap that never cuts. */
    public static final int NO_CAP = Integer.MAX_VALUE;

    /** A block offset from the center of a shape. */
    public record Offset(int x, int y, int z) {

        public int distanceSquared() {
            return x * x + y * y + z * z;
        }

        public Block of(Block center) {
            return center.getRelative(x, y, z);
        }
    }

    private static final Comparator<Offset> NEAREST_FIRST = Comparator.comparingInt(Offset::distanceSquared)
            .thenComparingInt(Offset::x)
            .thenComparingInt(Offset::y)
            .thenComparingInt(Offset::z);

    private Shapes() {}

    /** A flat square, all at the center's height: {@code (2r+1)^2} blocks. */
    public static List<Offset> square(int radius, int cap) {
        List<Offset> out = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                out.add(new Offset(x, 0, z));
            }
        }
        return finish(out, cap);
    }

    /** A flat disc, all at the center's height: the blocks with {@code x^2 + z^2 <= r^2}. */
    public static List<Offset> disc(int radius, int cap) {
        List<Offset> out = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= radius * radius) {
                    out.add(new Offset(x, 0, z));
                }
            }
        }
        return finish(out, cap);
    }

    /** A box: {@code below}/{@code above} blocks under/over the center, {@code radiusX}/{@code radiusZ} to each side. */
    public static List<Offset> box(int radiusX, int below, int above, int radiusZ, int cap) {
        List<Offset> out = new ArrayList<>();
        for (int x = -radiusX; x <= radiusX; x++) {
            for (int z = -radiusZ; z <= radiusZ; z++) {
                for (int y = -below; y <= above; y++) {
                    out.add(new Offset(x, y, z));
                }
            }
        }
        return finish(out, cap);
    }

    /** A vertical cylinder: the {@link #disc} of {@code radius}, {@code height} blocks up and down. */
    public static List<Offset> cylinder(int radius, int height, int cap) {
        List<Offset> out = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= radius * radius) {
                    for (int y = -height; y <= height; y++) {
                        out.add(new Offset(x, y, z));
                    }
                }
            }
        }
        return finish(out, cap);
    }

    /** A ball: the blocks with {@code x^2 + y^2 + z^2 <= r^2}. */
    public static List<Offset> sphere(int radius, int cap) {
        List<Offset> out = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z <= radius * radius) {
                        out.add(new Offset(x, y, z));
                    }
                }
            }
        }
        return finish(out, cap);
    }

    /** A cube: {@code (2r+1)^3} blocks. */
    public static List<Offset> cube(int radius, int cap) {
        List<Offset> out = new ArrayList<>();
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    out.add(new Offset(x, y, z));
                }
            }
        }
        return finish(out, cap);
    }

    /**
     * A straight line of {@code length} blocks along an axis, starting one block from the center. {@code dx},
     * {@code dy}, {@code dz} is the direction: exactly one of them is -1 or 1, the others 0.
     */
    public static List<Offset> line(int dx, int dy, int dz, int length, int cap) {
        requireAxis(dx, dy, dz);
        List<Offset> out = new ArrayList<>();
        for (int step = 1; step <= length; step++) {
            out.add(new Offset(dx * step, dy * step, dz * step));
        }
        return finish(out, cap);
    }

    /**
     * A cone along an axis ({@code dx}, {@code dy}, {@code dz} as for {@link #line}), starting one block from the
     * center. At step {@code s} (1 to {@code length}) it holds the blocks within {@code floor(s * spread)} of the
     * axis (square cross-section), so {@code spread} 0 is a line and 0.5 widens by one block every 2 steps.
     */
    public static List<Offset> cone(int dx, int dy, int dz, int length, double spread, int cap) {
        requireAxis(dx, dy, dz);
        List<Offset> out = new ArrayList<>();
        for (int step = 1; step <= length; step++) {
            int width = (int) Math.floor(step * spread);
            for (int a = -width; a <= width; a++) {
                for (int b = -width; b <= width; b++) {
                    // a and b run on the two axes that are not the direction.
                    if (dx != 0) {
                        out.add(new Offset(dx * step, a, b));
                    } else if (dy != 0) {
                        out.add(new Offset(a, dy * step, b));
                    } else {
                        out.add(new Offset(a, b, dz * step));
                    }
                }
            }
        }
        return finish(out, cap);
    }

    private static List<Offset> finish(List<Offset> offsets, int cap) {
        if (cap >= offsets.size()) {
            // Nothing is cut: skip the sort (a big scan like Ore Sense runs on the main thread).
            return offsets;
        }
        List<Offset> sorted = new ArrayList<>(offsets);
        sorted.sort(NEAREST_FIRST);
        return sorted.subList(0, Math.max(0, cap));
    }

    private static void requireAxis(int dx, int dy, int dz) {
        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != 1) {
            throw new IllegalArgumentException("direction must be one axis: " + dx + "," + dy + "," + dz);
        }
    }
}

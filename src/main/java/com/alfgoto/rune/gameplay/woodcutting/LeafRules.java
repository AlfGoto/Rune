package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.foundations.area.Shapes;
import java.util.ArrayList;
import java.util.List;

/** The ids and the Leaf Fall shape of the leaf Runes, with no Bukkit in them so they can be tested. */
public final class LeafRules {

    /** Effect id of Leaf Fall: the radius in blocks. */
    public static final String LEAF_FALL = "leaf_fall";

    /** Effect id of Orchard: extra apple and sapling rolls, in percent. */
    public static final String ORCHARD = "orchard";

    /** Effect id of the Golden Bough Trait: chance in percent of a golden apple from an oak leaf. */
    public static final String GOLDEN_APPLE = "golden_apple_leaves";

    /** Effect id of the Golden Bough Trait: chance in percent of an enchanted golden apple from an oak leaf. */
    public static final String ENCHANTED_GOLDEN_APPLE = "enchanted_golden_apple_leaves";

    /** Effect id of Canopy Stride: move speed on leaves and logs, in percent. */
    public static final String CANOPY_STRIDE = "canopy_stride";

    /** A block position relative to the broken log. */
    public record Offset(int x, int y, int z) {}

    private LeafRules() {}

    /** Every offset within {@code radius} blocks of the broken log (a sphere), the log itself excluded. */
    public static List<Offset> offsets(double radius) {
        List<Offset> list = new ArrayList<>();
        int max = (int) Math.floor(radius);
        double squared = radius * radius;
        // A cube, then the exact distance test: the radius may have a fraction a whole-number sphere would cut.
        for (Shapes.Offset o : Shapes.cube(max, Shapes.NO_CAP)) {
            int distance = o.distanceSquared();
            if (distance != 0 && distance <= squared) {
                list.add(new Offset(o.x(), o.y(), o.z()));
            }
        }
        return list;
    }
}

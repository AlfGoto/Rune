package com.alfgoto.rune.content.runes;

/** Pure range check of the Allay Collector: is a drop within {@code radius} blocks of the Allay? */
final class AllayCollectorRange {

    private AllayCollectorRange() {}

    static boolean within(double dx, double dy, double dz, double radius) {
        return radius > 0 && dx * dx + dy * dy + dz * dz <= radius * radius;
    }
}

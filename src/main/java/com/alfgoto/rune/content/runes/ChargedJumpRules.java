package com.alfgoto.rune.content.runes;

/**
 * The maths of the Charged Jump (docs/jobs/agility.md): blocks gained by a charge, and the pushes that reach a
 * height. A push is the upward velocity (blocks per tick) set on the player for one tick. Heights use vanilla jump
 * physics (gravity 0.08, drag 0.98).
 *
 * @param stepTicks ticks of charge for one step
 */
record ChargedJumpRules(int stepTicks) {

    /** The upward speed of a vanilla jump, and what each Jump Boost level adds. */
    static final double JUMP_SPEED = 0.42;

    static final double JUMP_BOOST_SPEED = 0.1;

    /** The strongest single push: Paper clamps a velocity to 4 blocks per tick on each axis. */
    static final double MAX_PUSH = 3.9;

    private static final double GRAVITY = 0.08;
    private static final double DRAG = 0.98;

    /**
     * {@code fullPushes} ticks at {@link #MAX_PUSH}, then one push of {@code lastPush} that the player coasts on.
     */
    record Launch(int fullPushes, double lastPush) {}

    /** The full steps in {@code ticks} of charge. No maximum. */
    int steps(int ticks) {
        return ticks / stepTicks;
    }

    /** The blocks added to the jump by {@code ticks} of charge, at {@code perStep} blocks per step. */
    double bonus(int ticks, double perStep) {
        return steps(ticks) * perStep;
    }

    /** How high the feet go after one push of {@code speed}. */
    static double apex(double speed) {
        double height = 0;
        for (double v = speed; v > 0; v = (v - GRAVITY) * DRAG) {
            height += v;
        }
        return height;
    }

    /** The pushes that take the feet {@code height} blocks up: one push, or several when one is too weak. */
    static Launch launch(double height) {
        double coast = apex(MAX_PUSH);
        int fullPushes = height <= coast ? 0 : (int) Math.ceil((height - coast) / MAX_PUSH);
        return new Launch(fullPushes, speedFor(height - fullPushes * MAX_PUSH));
    }

    /** The single push (at most {@link #MAX_PUSH}) that reaches {@code height}. */
    private static double speedFor(double height) {
        double low = 0;
        double high = MAX_PUSH;
        for (int i = 0; i < 40; i++) {
            double middle = (low + high) / 2;
            if (apex(middle) < height) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high;
    }
}

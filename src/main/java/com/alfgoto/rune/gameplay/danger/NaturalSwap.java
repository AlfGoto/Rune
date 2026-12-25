package com.alfgoto.rune.gameplay.danger;

/**
 * True while {@link MobBoostListener} replaces a natural spawn with a table mob (D33): that spawn has the CUSTOM
 * reason, but it is still a natural one. Server thread only.
 */
public final class NaturalSwap {

    private static boolean active;

    private NaturalSwap() {}

    public static boolean active() {
        return active;
    }

    static void run(Runnable spawn) {
        active = true;
        try {
            spawn.run();
        } finally {
            active = false;
        }
    }
}

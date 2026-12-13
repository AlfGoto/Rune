package com.alfgoto.rune.gameplay.allay;

/** What the Allay does this beat to stay close to its player (D36). Pure rule, no Bukkit. */
public final class AllayFollow {

    /** The move for one beat. */
    public enum Move {
        /** Jump next to the player: other world, or farther than the max distance. */
        TELEPORT,
        /** Fly towards the player. */
        FLY,
        /** Close enough: hover. */
        HOVER
    }

    private AllayFollow() {}

    public static Move decide(boolean sameWorld, double distance, double followDistance, double maxDistance) {
        if (!sameWorld || distance > maxDistance) {
            return Move.TELEPORT;
        }
        return distance > followDistance ? Move.FLY : Move.HOVER;
    }
}

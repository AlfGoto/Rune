package com.alfgoto.rune.gameplay.fishing;

/**
 * Why a Fishing Spot cannot be somewhere ({@link FishingSpots#problemAt}). From the furthest from a valid place to the
 * closest one: the order picks the answer.
 */
public enum SpotProblem {
    /** No water there (lava spots come with lava fishing). */
    NO_WATER,
    /** Less than 3x3 blocks of water. */
    TOO_SMALL,
    /** Not 2 blocks deep. */
    TOO_SHALLOW,
    /** Something is above the water (a block, ice, a lily pad). */
    COVERED,
    /** Not open to the sky, outside the cave biomes. */
    UNDERGROUND,
    /** A spot is already there. */
    TAKEN
}

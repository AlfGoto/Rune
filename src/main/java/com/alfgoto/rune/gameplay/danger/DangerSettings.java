package com.alfgoto.rune.gameplay.danger;

/**
 * Danger Level numbers (config {@code danger.*}).
 *
 * @param blocksPerLevel blocks from the world spawn for 1 Danger Level in the Overworld
 * @param overworldCurve multiplier of the distance part in the Overworld
 * @param netherCurve multiplier in the Nether (steeper)
 * @param endCurve multiplier in the End (same as the Overworld)
 * @param nightBonus flat Danger Level added at night in the Overworld, not underground
 * @param undergroundSkyLight sky light at or below this value counts as underground
 * @param overworldBase flat Danger Level everywhere in the Overworld (danger is everywhere)
 * @param netherBase flat Danger Level everywhere in the Nether
 * @param endBase flat Danger Level everywhere in the End
 */
public record DangerSettings(
        double blocksPerLevel,
        double overworldCurve,
        double netherCurve,
        double endCurve,
        double nightBonus,
        int undergroundSkyLight,
        double overworldBase,
        double netherBase,
        double endBase) {}

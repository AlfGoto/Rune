package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.effects.Stacking;
import java.util.List;

/**
 * Shotgun maths (docs/cursed-runes/shotgun.md): a Cursed wand Rune. Rank N = more beams in a wide random cone, but a
 * shorter range. Pure; the beams are fired by {@code content.items.WandBeams}.
 */
public final class Shotgun {

    /** Effect id of the Shotgun Rune. Its value is its Rank. */
    public static final String EFFECT = "shotgun";

    private Shotgun() {}

    /** The numbers of the Rune (config {@code runes.shotgun}). Rank N = value + (N - 1) x per-rank. */
    public record Numbers(
            double beams,
            double beamsPerRank,
            double rangeCut,
            double rangeCutPerRank,
            double coneDegrees,
            double coneDegreesPerRank,
            int maxBeams) {

        /** Reads the config (a missing key throws; the Rune's {@code require} fails the build on it first). */
        public static Numbers of(RuneConfig config) {
            return new Numbers(
                    config.runeNumber(EFFECT, "beams").orElseThrow(),
                    config.runeNumber(EFFECT, "beams-per-rank").orElseThrow(),
                    config.runeNumber(EFFECT, "range-cut").orElseThrow(),
                    config.runeNumber(EFFECT, "range-cut-per-rank").orElseThrow(),
                    config.runeNumber(EFFECT, "cone-degrees").orElseThrow(),
                    config.runeNumber(EFFECT, "cone-degrees-per-rank").orElseThrow(),
                    (int) config.runeNumber(EFFECT, "max-beams").orElseThrow());
        }

        /** Extra beams of a Rank. */
        public int beamsAt(int rank) {
            return rank <= 0 ? 0 : (int) Math.round(beams + (rank - 1) * beamsPerRank);
        }

        /** The % of range lost at a Rank. */
        public double rangeCutAt(int rank) {
            return rank <= 0 ? 0 : Math.min(100, rangeCut + (rank - 1) * rangeCutPerRank);
        }

        /** The full width of the cone at a Rank, in degrees. */
        public double coneAt(int rank) {
            return rank <= 0 ? 0 : coneDegrees + (rank - 1) * coneDegreesPerRank;
        }

        /** Beams of one shot: the base beam, Multishot's extras and Shotgun's, never more than {@code maxBeams}. */
        public int totalBeams(int multishotExtra, int rank) {
            return Math.min(maxBeams, 1 + Math.max(0, multishotExtra) + beamsAt(rank));
        }

        /** The range left after the curse: applied last, over every range bonus, so nothing erases it. */
        public double range(double range, int rank) {
            return range * (1 - rangeCutAt(rank) / 100);
        }
    }

    /** The Rank of Shotgun among {@code sources} (0 when there is none). */
    public static int rank(List<Stacking.Source> sources) {
        return Math.max(0, (int) Math.round(Stacking.total(EFFECT, sources)));
    }
}

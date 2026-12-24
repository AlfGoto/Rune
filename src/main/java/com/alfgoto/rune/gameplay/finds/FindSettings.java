package com.alfgoto.rune.gameplay.finds;

import com.alfgoto.rune.text.Rarity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.jetbrains.annotations.Nullable;

/**
 * The shared Find settings, read from {@code finds} in the config: the Area rule, the bone-meal rule and the
 * per-Job rules (bonus Job XP on or off, and its amount by Rarity: D11).
 */
public final class FindSettings {

    /** Default of {@code finds.area-multiplier}. */
    static final double DEFAULT_AREA_MULTIPLIER = 0.25;

    /** Default of {@code finds.bonemeal-multiplier} (D13). */
    static final double DEFAULT_BONEMEAL_MULTIPLIER = 0.25;

    private final double area;
    private final double bonemeal;
    private final Map<String, double[]> bonusXp;

    private FindSettings(double area, double bonemeal, Map<String, double[]> bonusXp) {
        this.area = area;
        this.bonemeal = bonemeal;
        this.bonusXp = bonusXp;
    }

    /** Settings with the defaults and no bonus XP, with this Area multiplier. */
    public static FindSettings of(double area) {
        return new FindSettings(area, DEFAULT_BONEMEAL_MULTIPLIER, Map.of());
    }

    /** Settings with the defaults, the Area multiplier and a Job whose Finds give this XP for every Rarity. */
    public static FindSettings withBonusXp(double area, String jobId, double xp) {
        double[] amounts = new double[Rarity.normal().size()];
        java.util.Arrays.fill(amounts, xp);
        return new FindSettings(area, DEFAULT_BONEMEAL_MULTIPLIER, Map.of(jobId, amounts));
    }

    /** Reads the {@code finds} section; {@code null} = every default. */
    public static FindSettings from(@Nullable ConfigurationSection config) {
        if (config == null) {
            return of(DEFAULT_AREA_MULTIPLIER);
        }
        Map<String, double[]> bonusXp = new HashMap<>();
        ConfigurationSection jobs = config.getConfigurationSection("jobs");
        if (jobs != null) {
            for (String jobId : jobs.getKeys(false)) {
                ConfigurationSection job = jobs.getConfigurationSection(jobId);
                if (job == null || !job.getBoolean("bonus-xp", false)) {
                    continue;
                }
                List<Double> list = job.getDoubleList("xp-by-rarity");
                double[] amounts = new double[Rarity.normal().size()];
                for (int i = 0; i < amounts.length && i < list.size(); i++) {
                    amounts[i] = Math.max(0, list.get(i));
                }
                bonusXp.put(jobId, amounts);
            }
        }
        return new FindSettings(
                config.getDouble("area-multiplier", DEFAULT_AREA_MULTIPLIER),
                config.getDouble("bonemeal-multiplier", DEFAULT_BONEMEAL_MULTIPLIER),
                bonusXp);
    }

    /** Chance multiplier of a block broken by an area effect or an Allay. */
    public double area() {
        return area;
    }

    /** Chance multiplier of a block grown with bone meal. */
    public double bonemeal() {
        return bonemeal;
    }

    /** The bonus Job XP a Find of this Job and Rarity gives; 0 when the Job has the bonus off. */
    public double bonusXp(String jobId, Rarity rarity) {
        double[] amounts = bonusXp.get(jobId);
        return amounts == null ? 0 : amounts[rarity.ordinal()];
    }
}

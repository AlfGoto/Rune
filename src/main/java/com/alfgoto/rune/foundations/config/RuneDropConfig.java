package com.alfgoto.rune.foundations.config;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;

/** Which Rune drops where, and how often (config {@code rune-drops}, docs/rewards.md). Keys are Rune ids. */
public record RuneDropConfig(Map<String, Set<String>> jobsByRune, Map<String, Double> weights) {

    private static final String JOBS = "rune-drops.jobs";
    private static final String WEIGHTS = "rune-drops.weights";

    static RuneDropConfig load(ConfigurationSection section, Logger logger) {
        Map<String, Set<String>> jobsByRune = new HashMap<>();
        ConfigurationSection jobs = section.getConfigurationSection(JOBS);
        if (jobs != null) {
            for (String job : jobs.getKeys(false)) {
                for (String rune : jobs.getStringList(job)) {
                    jobsByRune.computeIfAbsent(rune, id -> new TreeSet<>()).add(job);
                }
            }
        }
        jobsByRune.replaceAll((rune, ids) -> Collections.unmodifiableSet(ids));
        Map<String, Double> weights = new HashMap<>();
        ConfigurationSection numbers = section.getConfigurationSection(WEIGHTS);
        if (numbers != null) {
            for (String rune : numbers.getKeys(false)) {
                double weight = numbers.getDouble(rune, -1);
                if (weight > 0 && Double.isFinite(weight)) {
                    weights.put(rune, weight);
                } else {
                    logger.severe("Config '" + WEIGHTS + "." + rune + "' must be a number above 0. Using 1.");
                }
            }
        }
        return new RuneDropConfig(Map.copyOf(jobsByRune), Map.copyOf(weights));
    }

    /** The Job ids whose Caches lean towards this Rune; empty for a Rune in no list. */
    public Set<String> jobs(String runeId) {
        return jobsByRune.getOrDefault(runeId, Set.of());
    }

    /** How often it drops next to the other Runes of its Rarity: 1 = normal. */
    public double weight(String runeId) {
        return weights.getOrDefault(runeId, 1.0);
    }
}

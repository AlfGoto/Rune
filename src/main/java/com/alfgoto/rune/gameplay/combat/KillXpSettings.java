package com.alfgoto.rune.gameplay.combat;

import com.alfgoto.rune.gameplay.jobs.RepeatGuard;
import java.util.EnumMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;

/**
 * Numbers of the kill XP (docs/jobs/combat-archery.md, "XP"), from {@code config/combat.yml}.
 *
 * @param mobXp base Job XP per mob type
 * @param dangerBonus XP bonus per Danger Level (0.05 = +5%)
 * @param spawnerMultiplier XP multiplier for a mob that came from a spawner
 * @param repeatRadius blocks: kills closer than this to a new kill count as "the same spot"
 * @param repeatWindowSeconds how long a kill is remembered
 * @param repeatFreeKills kills in the same spot that still give full XP
 * @param repeatStep XP share lost for each kill past the free ones
 * @param repeatMinMultiplier floor of the repeat multiplier
 * @param slimeMinSize smaller slimes and magma cubes give no XP (the splits would be a farm)
 */
public record KillXpSettings(
        Map<EntityType, Double> mobXp,
        double dangerBonus,
        double spawnerMultiplier,
        double repeatRadius,
        int repeatWindowSeconds,
        int repeatFreeKills,
        double repeatStep,
        double repeatMinMultiplier,
        int slimeMinSize) {

    public KillXpSettings {
        mobXp = Map.copyOf(mobXp);
    }

    /** The rules of the anti-farm for repeated kills. */
    RepeatGuard.Rules repeatRules() {
        return new RepeatGuard.Rules(
                repeatRadius, repeatWindowSeconds, repeatFreeKills, repeatStep, repeatMinMultiplier);
    }

    /** Reads the {@code combat.kill-xp} section of the config. */
    public static KillXpSettings read(ConfigurationSection root) {
        ConfigurationSection section = root.getConfigurationSection("combat.kill-xp");
        if (section == null) {
            throw new IllegalStateException("Missing config section combat.kill-xp");
        }
        Map<EntityType, Double> xp = new EnumMap<>(EntityType.class);
        ConfigurationSection mobs = section.getConfigurationSection("mobs");
        if (mobs != null) {
            for (String key : mobs.getKeys(false)) {
                xp.put(EntityType.valueOf(key), mobs.getDouble(key));
            }
        }
        return new KillXpSettings(
                xp,
                section.getDouble("danger-bonus"),
                section.getDouble("spawner-multiplier"),
                section.getDouble("repeat.radius"),
                section.getInt("repeat.window-seconds"),
                section.getInt("repeat.free-kills"),
                section.getDouble("repeat.step"),
                section.getDouble("repeat.min-multiplier"),
                section.getInt("slime-min-size"));
    }
}

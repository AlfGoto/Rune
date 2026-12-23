package com.alfgoto.rune.foundations.config;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Balancing numbers of Rune Tools, read from the {@code tools} section of config.yml: base speed and
 * durability by Harvest Tier, the Epic+ values, and slots and Capacity by Rarity.
 * A bad value logs a clear error and falls back to the default.
 */
public record ToolConfig(
        List<Double> speedByTier,
        double epicSpeed,
        List<Integer> durabilityByTier,
        int epicDurability,
        List<Integer> slotsByRarity,
        List<Integer> capacityByRarity,
        int pickaxeMasteryActions,
        int axeMasteryActions,
        int hoeMasteryActions,
        int shovelMasteryActions,
        int weaponMasteryKills,
        int rodMasteryCatches,
        double masteryMaxBonus,
        List<Double> shovelDamageByTier,
        double epicShovelDamage,
        double shovelAttackSpeed,
        double hoeDamage,
        List<Double> hoeAttackSpeedByTier,
        List<Double> swordDamageByTier,
        double epicSwordDamage,
        double daggerDamageFactor,
        double swordAttackSpeed,
        double daggerAttackSpeed,
        double daggerMoveSpeedPercent,
        double axeDamage,
        double axeAttackSpeed,
        List<Double> bowDamageByRarity,
        List<Double> crossbowDamageByRarity,
        double bowAttackSpeed,
        double crossbowAttackSpeed,
        List<Double> wandDamageByRarity,
        List<Double> wandAttackSpeedByRarity,
        double tridentDamage,
        double tridentThrowDamage,
        double tridentAttackSpeed) {

    public static final String SPEED_BY_TIER = "tools.speed-by-tier";
    public static final String EPIC_SPEED = "tools.epic-speed";
    public static final String DURABILITY_BY_TIER = "tools.durability-by-tier";
    public static final String EPIC_DURABILITY = "tools.epic-durability";
    public static final String SLOTS_BY_RARITY = "tools.slots-by-rarity";
    public static final String CAPACITY_BY_RARITY = "tools.capacity-by-rarity";
    public static final String PICKAXE_MASTERY_ACTIONS = "tools.mastery.pickaxe-actions";
    public static final String AXE_MASTERY_ACTIONS = "tools.mastery.axe-actions";
    public static final String HOE_MASTERY_ACTIONS = "tools.mastery.hoe-actions";
    public static final String SHOVEL_MASTERY_ACTIONS = "tools.mastery.shovel-actions";
    public static final String WEAPON_MASTERY_KILLS = "tools.mastery.weapon-kills";
    public static final String ROD_MASTERY_CATCHES = "tools.mastery.rod-catches";
    public static final String MASTERY_MAX_BONUS = "tools.mastery.max-bonus";
    public static final String SHOVEL_DAMAGE_BY_TIER = "tools.shovel-damage-by-tier";
    public static final String EPIC_SHOVEL_DAMAGE = "tools.epic-shovel-damage";
    public static final String SHOVEL_ATTACK_SPEED = "tools.shovel-attack-speed";
    public static final String HOE_DAMAGE = "tools.hoe-damage";
    public static final String HOE_ATTACK_SPEED_BY_TIER = "tools.hoe-attack-speed-by-tier";

    public static final String SWORD_DAMAGE_BY_TIER = "tools.sword-damage-by-tier";
    public static final String EPIC_SWORD_DAMAGE = "tools.epic-sword-damage";
    public static final String DAGGER_DAMAGE_FACTOR = "tools.dagger-damage-factor";
    public static final String SWORD_ATTACK_SPEED = "tools.sword-attack-speed";
    public static final String DAGGER_ATTACK_SPEED = "tools.dagger-attack-speed";
    public static final String DAGGER_MOVE_SPEED = "tools.dagger-move-speed";
    public static final String AXE_DAMAGE = "tools.axe-damage";
    public static final String AXE_ATTACK_SPEED = "tools.axe-attack-speed";
    public static final String BOW_DAMAGE_BY_RARITY = "tools.bow-damage-by-rarity";
    public static final String CROSSBOW_DAMAGE_BY_RARITY = "tools.crossbow-damage-by-rarity";
    public static final String BOW_ATTACK_SPEED = "tools.bow-attack-speed";
    public static final String CROSSBOW_ATTACK_SPEED = "tools.crossbow-attack-speed";
    public static final String WAND_DAMAGE_BY_RARITY = "tools.wand-damage-by-rarity";
    public static final String WAND_ATTACK_SPEED_BY_RARITY = "tools.wand-attack-speed-by-rarity";

    public static final String TRIDENT_DAMAGE = "tools.trident-damage";
    public static final String TRIDENT_THROW_DAMAGE = "tools.trident-throw-damage";
    public static final String TRIDENT_ATTACK_SPEED = "tools.trident-attack-speed";

    /** One crossbow value per Rarity from Uncommon to Epic. */
    static final int CROSSBOW_RARITY_COUNT = 3;

    /** One value per Harvest Tier: stone, iron, diamond. */
    static final int TIER_COUNT = 3;
    /** One value per Rarity. */
    static final int RARITY_COUNT = 5;

    public ToolConfig {
        speedByTier = List.copyOf(speedByTier);
        durabilityByTier = List.copyOf(durabilityByTier);
        slotsByRarity = List.copyOf(slotsByRarity);
        capacityByRarity = List.copyOf(capacityByRarity);
        shovelDamageByTier = List.copyOf(shovelDamageByTier);
        hoeAttackSpeedByTier = List.copyOf(hoeAttackSpeedByTier);
        swordDamageByTier = List.copyOf(swordDamageByTier);
        bowDamageByRarity = List.copyOf(bowDamageByRarity);
        crossbowDamageByRarity = List.copyOf(crossbowDamageByRarity);
        wandDamageByRarity = List.copyOf(wandDamageByRarity);
        wandAttackSpeedByRarity = List.copyOf(wandAttackSpeedByRarity);
    }

    /** The bundled values. */
    public static ToolConfig defaults() {
        return RuneConfig.defaults().tools();
    }

    /** Reads the {@code tools} section. Bad or missing values are logged and replaced by the bundled values. */
    public static ToolConfig load(ConfigurationSection section, Logger logger) {
        return new ToolConfig(
                readNumbers(section, logger, SPEED_BY_TIER, TIER_COUNT, false),
                readNumber(section, logger, EPIC_SPEED),
                toInts(readNumbers(section, logger, DURABILITY_BY_TIER, TIER_COUNT, true)),
                (int) readNumber(section, logger, EPIC_DURABILITY),
                toInts(readNumbers(section, logger, SLOTS_BY_RARITY, RARITY_COUNT, true)),
                toInts(readNumbers(section, logger, CAPACITY_BY_RARITY, RARITY_COUNT, true)),
                (int) readNumber(section, logger, PICKAXE_MASTERY_ACTIONS),
                (int) readNumber(section, logger, AXE_MASTERY_ACTIONS),
                (int) readNumber(section, logger, HOE_MASTERY_ACTIONS),
                (int) readNumber(section, logger, SHOVEL_MASTERY_ACTIONS),
                (int) readNumber(section, logger, WEAPON_MASTERY_KILLS),
                (int) readNumber(section, logger, ROD_MASTERY_CATCHES),
                Math.min(1.0, readNumber(section, logger, MASTERY_MAX_BONUS)),
                readNumbers(section, logger, SHOVEL_DAMAGE_BY_TIER, TIER_COUNT, false),
                readNumber(section, logger, EPIC_SHOVEL_DAMAGE),
                readNumber(section, logger, SHOVEL_ATTACK_SPEED),
                readNumber(section, logger, HOE_DAMAGE),
                readNumbers(section, logger, HOE_ATTACK_SPEED_BY_TIER, TIER_COUNT, false),
                readNumbers(section, logger, SWORD_DAMAGE_BY_TIER, TIER_COUNT, false),
                readNumber(section, logger, EPIC_SWORD_DAMAGE),
                readNumber(section, logger, DAGGER_DAMAGE_FACTOR),
                readNumber(section, logger, SWORD_ATTACK_SPEED),
                readNumber(section, logger, DAGGER_ATTACK_SPEED),
                readNumber(section, logger, DAGGER_MOVE_SPEED),
                readNumber(section, logger, AXE_DAMAGE),
                readNumber(section, logger, AXE_ATTACK_SPEED),
                readNumbers(section, logger, BOW_DAMAGE_BY_RARITY, RARITY_COUNT, false),
                readNumbers(section, logger, CROSSBOW_DAMAGE_BY_RARITY, CROSSBOW_RARITY_COUNT, false),
                readNumber(section, logger, BOW_ATTACK_SPEED),
                readNumber(section, logger, CROSSBOW_ATTACK_SPEED),
                readNumbers(section, logger, WAND_DAMAGE_BY_RARITY, RARITY_COUNT, false),
                readNumbers(section, logger, WAND_ATTACK_SPEED_BY_RARITY, RARITY_COUNT, false),
                readNumber(section, logger, TRIDENT_DAMAGE),
                readNumber(section, logger, TRIDENT_THROW_DAMAGE),
                readNumber(section, logger, TRIDENT_ATTACK_SPEED));
    }

    private static double readNumber(ConfigurationSection s, Logger log, String path) {
        double fallback = BundledConfig.number(path);
        if (!s.contains(path, true)) {
            log.severe("Config '" + path + "' is missing. Using the bundled value " + fallback + ".");
            return fallback;
        }
        Object raw = s.get(path);
        if (!(raw instanceof Number n) || !Double.isFinite(n.doubleValue()) || n.doubleValue() <= 0) {
            log.severe("Config '" + path + "' must be a number greater than 0, got '" + raw + "'. Using the bundled value "
                    + fallback + ".");
            return fallback;
        }
        return n.doubleValue();
    }

    /** {@code whole}: the numbers must be whole (durability, slots, Capacity). Speeds may have decimals. */
    private static List<Double> readNumbers(
            ConfigurationSection s, Logger log, String path, int size, boolean whole) {
        List<Double> fallback = BundledConfig.numbers(path);
        if (!s.contains(path, true)) {
            log.severe("Config '" + path + "' is missing. Using the bundled value " + fallback + ".");
            return fallback;
        }
        List<?> raw = s.getList(path);
        if (raw == null || raw.size() != size) {
            log.severe("Config '" + path + "' must be a list of " + size + " numbers, got '" + s.get(path)
                    + "'. Using the bundled value " + fallback + ".");
            return fallback;
        }
        List<Double> out = new ArrayList<>();
        for (Object item : raw) {
            if (!(item instanceof Number n)
                    || !Double.isFinite(n.doubleValue())
                    || n.doubleValue() <= 0
                    || (whole && n.doubleValue() != Math.rint(n.doubleValue()))) {
                log.severe("Config '" + path + "' must only hold " + (whole ? "whole " : "")
                        + "numbers greater than 0, got '" + item + "'. Using the bundled value " + fallback + ".");
                return fallback;
            }
            out.add(n.doubleValue());
        }
        return out;
    }

    private static List<Double> toDoubles(List<Integer> values) {
        return values.stream().map(Integer::doubleValue).toList();
    }

    private static List<Integer> toInts(List<Double> values) {
        return values.stream().map(Double::intValue).toList();
    }
}

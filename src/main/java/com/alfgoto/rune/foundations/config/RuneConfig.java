package com.alfgoto.rune.foundations.config;

import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Balancing numbers read from config.yml.
 * A bad or missing value logs a clear error and falls back to the bundled value ({@link BundledConfig}).
 */
public final class RuneConfig {

    public static final String LEVEL_CURVE_BASE = "jobs.level-curve.base";
    public static final String LEVEL_CURVE_EXPONENT = "jobs.level-curve.exponent";
    public static final String ACCOUNT_CURVE_BASE = "account.level-curve.base";
    public static final String ACCOUNT_CURVE_EXPONENT = "account.level-curve.exponent";
    public static final String BONEMEAL_XP_MULTIPLIER = "jobs.bonemeal-multiplier";
    public static final String BLOCK_XP = "jobs.block-xp";
    public static final String QUEST_TIER_MULTIPLIERS = "quests.tier-multipliers";
    public static final String QUEST_TIER_MIN_LEVELS = "quests.tier-min-levels";
    public static final String QUEST_TIER_WEIGHT_BASE = "quests.tier-weights.base";
    public static final String QUEST_TIER_WEIGHT_PER_LEVEL = "quests.tier-weights.per-level";
    public static final String QUEST_MAX_REROLL_TOKENS = "quests.max-reroll-tokens";
    public static final String QUEST_REWARD_JOB_XP = "quests.reward-job-xp";
    public static final String QUEST_REWARD_ACCOUNT_XP = "quests.reward-account-xp";
    public static final String RUNE_COST_BASE = "capacity.rune-cost.base";
    public static final String RUNE_COST_PER_RANK = "capacity.rune-cost.per-rank";
    public static final String PLAYER_CAPACITY_BASE = "capacity.player.base";
    public static final String PLAYER_CAPACITY_PER_LEVEL = "capacity.player.per-account-level";
    public static final String PLAYER_CAPACITY_MAX = "capacity.player.max";
    public static final String REWARDS_RARITY_BOOST = "rewards.rarity-boost";
    public static final String REWARDS_ROLLS_BY_RARITY = "rewards.rolls-by-rarity";
    public static final String REWARDS_JOB_BIAS = "rewards.job-bias";
    public static final String UNLOCK_TREE_MAX_LEVEL = "unlock-tree.max-level";
    public static final String BOOK_CACHE_RARITY = "vanilla-overrides.book-cache-rarity";

    /** One multiplier per Rarity. */
    static final int QUEST_TIER_COUNT = 5;

    private static RuneConfig bundledDefaults;

    private final double levelCurveBase;
    private final double levelCurveExponent;
    private final double accountCurveBase;
    private final double accountCurveExponent;
    private final double bonemealXpMultiplier;
    private final Map<Material, Double> blockXp;
    private final List<Double> questTierMultipliers;
    private final List<Double> questTierMinLevels;
    private final List<Double> questTierWeightBase;
    private final List<Double> questTierWeightPerLevel;
    private final int questMaxRerollTokens;
    private final List<Double> questRewardJobXp;
    private final List<Double> questRewardAccountXp;
    private final List<Double> runeCostBase;
    private final double runeCostPerRank;
    private final int playerCapacityBase;
    private final int playerCapacityPerLevel;
    private final int playerCapacityMax;
    private final List<Double> rewardsRarityBoost;
    private final List<Integer> rewardsRollsByRarity;
    private final double rewardsJobBias;
    private final ToolConfig tools;
    private final ArmorConfig armor;
    private final SpeedRuneConfig speedRunes;
    private int unlockTreeMaxLevel;
    private CacheConfig caches;
    private RuneDropConfig runeDrops;
    private StructureLootConfig structureLoot;
    private ConfigurationSection runes; // the 'runes' section, null when there is none
    private ConfigurationSection traitSection; // the 'traits' section, null when there is none
    private Rarity bookCacheRarity;
    private TraitConfig traits;
    private Logger logger = Logger.getLogger("Rune");

    private RuneConfig(
            double base,
            double exponent,
            double accountBase,
            double accountExponent,
            double bonemealXpMultiplier,
            Map<Material, Double> blockXp,
            List<Double> tiers,
            List<Double> minLevels,
            List<Double> weightBase,
            List<Double> weightPerLevel,
            int maxRerollTokens,
            List<Double> questRewardJobXp,
            List<Double> questRewardAccountXp,
            List<Double> runeCostBase,
            double runeCostPerRank,
            int playerCapacityBase,
            int playerCapacityPerLevel,
            int playerCapacityMax,
            List<Double> rewardsRarityBoost,
            List<Double> rewardsRollsByRarity,
            double rewardsJobBias,
            ToolConfig tools,
            ArmorConfig armor,
            SpeedRuneConfig speedRunes) {
        this.rewardsRarityBoost = List.copyOf(rewardsRarityBoost);
        this.rewardsRollsByRarity = rewardsRollsByRarity.stream()
                .map(rolls -> (int) Math.min(1000, Math.max(1, Math.round(rolls))))
                .toList();
        this.rewardsJobBias = rewardsJobBias;
        this.playerCapacityBase = playerCapacityBase;
        this.playerCapacityPerLevel = playerCapacityPerLevel;
        this.playerCapacityMax = playerCapacityMax;
        this.runeCostBase = List.copyOf(runeCostBase);
        this.runeCostPerRank = runeCostPerRank;
        this.tools = tools;
        this.armor = armor;
        this.speedRunes = speedRunes;
        this.questMaxRerollTokens = maxRerollTokens;
        this.questRewardJobXp = List.copyOf(questRewardJobXp);
        this.questRewardAccountXp = List.copyOf(questRewardAccountXp);
        this.questTierMinLevels = List.copyOf(minLevels);
        this.questTierWeightBase = List.copyOf(weightBase);
        this.questTierWeightPerLevel = List.copyOf(weightPerLevel);
        this.levelCurveBase = base;
        this.levelCurveExponent = exponent;
        this.accountCurveBase = accountBase;
        this.accountCurveExponent = accountExponent;
        this.bonemealXpMultiplier = bonemealXpMultiplier;
        this.blockXp = Map.copyOf(blockXp);
        this.questTierMultipliers = List.copyOf(tiers);
    }

    /** The bundled config.yml, read once. The only place a default value lives. */
    public static synchronized RuneConfig defaults() {
        if (bundledDefaults == null) {
            bundledDefaults = load(BundledConfig.section(), BundledConfig.STRICT);
        }
        return bundledDefaults;
    }

    /** Reads the config. A bad or missing value is logged as an error and the bundled value is used. */
    public static RuneConfig load(ConfigurationSection section, Logger logger) {
        double base = readPositive(section, logger, LEVEL_CURVE_BASE);
        double exponent = readPositive(section, logger, LEVEL_CURVE_EXPONENT);
        double accountBase = readPositive(section, logger, ACCOUNT_CURVE_BASE);
        double accountExponent =
                readPositive(section, logger, ACCOUNT_CURVE_EXPONENT);
        double bonemeal = readPositive(section, logger, BONEMEAL_XP_MULTIPLIER);
        Map<Material, Double> blockXp = readBlockXp(section, logger);
        List<Double> tiers = readList(section, logger, QUEST_TIER_MULTIPLIERS, true);
        List<Double> minLevels =
                readList(section, logger, QUEST_TIER_MIN_LEVELS, true);
        List<Double> weightBase =
                readList(section, logger, QUEST_TIER_WEIGHT_BASE, false);
        List<Double> weightPerLevel = readList(
                section, logger, QUEST_TIER_WEIGHT_PER_LEVEL, false);
        int maxTokens = (int) Math.min(
                1_000_000,
                readPositive(section, logger, QUEST_MAX_REROLL_TOKENS));
        List<Double> rewardJobXp = readList(section, logger, QUEST_REWARD_JOB_XP, true);
        List<Double> rewardAccountXp =
                readList(section, logger, QUEST_REWARD_ACCOUNT_XP, true);
        List<Double> costBase = readList(section, logger, RUNE_COST_BASE, true);
        double costPerRank = readPositive(section, logger, RUNE_COST_PER_RANK);
        int capacityBase = readCount(section, logger, PLAYER_CAPACITY_BASE);
        int capacityPerLevel =
                readCount(section, logger, PLAYER_CAPACITY_PER_LEVEL);
        int capacityMax = readCount(section, logger, PLAYER_CAPACITY_MAX);
        List<Double> rarityBoost =
                readList(section, logger, REWARDS_RARITY_BOOST, true);
        List<Double> rollsByRarity =
                readList(section, logger, REWARDS_ROLLS_BY_RARITY, true);
        double jobBias = readPositive(section, logger, REWARDS_JOB_BIAS);
        if (jobBias > 1) {
            logger.severe("Config '" + REWARDS_JOB_BIAS + "' must be a chance from 0 to 1, got " + jobBias
                    + ". Using the bundled value " + BundledConfig.number(REWARDS_JOB_BIAS) + ".");
            jobBias = BundledConfig.number(REWARDS_JOB_BIAS);
        }
        RuneConfig loaded = new RuneConfig(
                base,
                exponent,
                accountBase,
                accountExponent,
                bonemeal,
                blockXp,
                tiers,
                minLevels,
                weightBase,
                weightPerLevel,
                maxTokens,
                rewardJobXp,
                rewardAccountXp,
                costBase,
                costPerRank,
                capacityBase,
                capacityPerLevel,
                capacityMax,
                rarityBoost,
                rollsByRarity,
                jobBias,
                ToolConfig.load(section, logger),
                ArmorConfig.load(section, logger),
                SpeedRuneConfig.load(section, logger));
        loaded.logger = logger;
        loaded.runes = section.getConfigurationSection("runes");
        loaded.traitSection = section.getConfigurationSection("traits");
        loaded.unlockTreeMaxLevel = readCount(section, logger, UNLOCK_TREE_MAX_LEVEL);
        loaded.caches = CacheConfig.load(section, logger);
        loaded.runeDrops = RuneDropConfig.load(section, logger);
        loaded.structureLoot = StructureLootConfig.load(section, logger);
        loaded.traits = TraitConfig.load(section, logger);
        loaded.bookCacheRarity = Rarity.fromId(BundledConfig.string(BOOK_CACHE_RARITY));
        String bookRarity = section.getString(BOOK_CACHE_RARITY, null);
        if (bookRarity == null) {
            logger.severe("Config '" + BOOK_CACHE_RARITY + "' is missing. Using the bundled value "
                    + loaded.bookCacheRarity.id() + ".");
        } else {
            Rarity parsed = Rarity.fromId(bookRarity);
            if (parsed == null) {
                logger.severe("Config '" + BOOK_CACHE_RARITY + "' must be a Rarity (common, uncommon, rare, epic,"
                        + " legendary), got '" + bookRarity + "'. Using the bundled value "
                        + loaded.bookCacheRarity.id() + ".");
            } else {
                loaded.bookCacheRarity = parsed;
            }
        }
        return loaded;
    }

    /** Rarity of the Rune Cache that replaces each enchanted book in loot, fishing and trades. */
    public Rarity bookCacheRarity() {
        return bookCacheRarity;
    }

    /** The last Job Level the Unlock Tree and the Job page check for unlocks ({@code unlock-tree.max-level}). */
    public int unlockTreeMaxLevel() {
        return unlockTreeMaxLevel;
    }

    /** Rune Cache drop chance and Milestone Cache table. */
    public CacheConfig caches() {
        return caches;
    }

    /** The Relics and Blueprints injected into structure chests. */
    public StructureLootConfig structureLoot() {
        return structureLoot;
    }

    /** Copper and Momentum Trait balancing. */
    public TraitConfig traits() {
        return traits;
    }

    /** Mining speed Runes balancing: Efficiency. */
    public SpeedRuneConfig speedRunes() {
        return speedRunes;
    }

    /**
     * A number of a Rune from {@code runes.<runeId>.<key>} (e.g. {@code runes.fortune.base}). Empty when the
     * value is missing or not a finite number.
     */
    public OptionalDouble runeNumber(String runeId, String key) {
        if (runes == null
                || !(runes.get(runeId + "." + key) instanceof Number n)
                || !Double.isFinite(n.doubleValue())) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(n.doubleValue());
    }

    /**
     * A number of a Trait from {@code traits.<traitId>.<key>} (e.g. {@code traits.climb_speed.percent}). A missing
     * or bad value (not a positive finite number) logs an error and uses the bundled value. A key the bundled
     * file does not have is a bug: it logs an error and gives 0.
     */
    public double traitNumber(String traitId, String key) {
        String path = traitId + "." + key;
        Object raw = traitSection == null ? null : traitSection.get(path);
        if (raw instanceof Number n && Double.isFinite(n.doubleValue()) && n.doubleValue() > 0) {
            return n.doubleValue();
        }
        Object bundled = BundledConfig.section().get("traits." + path);
        if (!(bundled instanceof Number b)) {
            logger.severe("Config 'traits." + path + "' is missing from the bundled config.yml. Using 0.");
            return 0;
        }
        logger.severe("Config 'traits." + path + "' "
                + (raw == null ? "is missing" : "must be a number greater than 0, got '" + raw + "'")
                + ". Using the bundled value " + b + ".");
        return b.doubleValue();
    }

    /** Rune Tool balancing: speed, durability, slots and Capacity. */
    public ToolConfig tools() {
        return tools;
    }

    /** Rune Armor balancing: protection, durability, toughness. */
    public ArmorConfig armor() {
        return armor;
    }

    /** XP to reach the next level: base x level^exponent. */
    public double xpToNextLevel(int level) {
        return levelCurveBase * Math.pow(level, levelCurveExponent);
    }

    public double levelCurveBase() {
        return levelCurveBase;
    }

    public double levelCurveExponent() {
        return levelCurveExponent;
    }

    public double accountCurveBase() {
        return accountCurveBase;
    }

    public double accountCurveExponent() {
        return accountCurveExponent;
    }

    /** Job XP multiplier for blocks grown with bone meal (0.25). */
    public double bonemealXpMultiplier() {
        return bonemealXpMultiplier;
    }

    /** Base Job XP per block broken. A block that is not listed gives no XP. */
    public Map<Material, Double> blockXp() {
        return blockXp;
    }

    /** Quest Tier multipliers, lowest Tier first. */
    public List<Double> questTierMultipliers() {
        return questTierMultipliers;
    }

    /** Lowest Job Level at which each Quest Tier can be drawn, lowest Tier first (Epic 15, Legendary 25). */
    public List<Double> questTierMinLevels() {
        return questTierMinLevels;
    }

    /** Quest Tier draw weight at Job Level 0, lowest Tier first. */
    public List<Double> questTierWeightBase() {
        return questTierWeightBase;
    }

    /** Capacity Cost of a Rank 1 Rune, one per Rarity, lowest first (1, 2, 3, 5, 8). */
    public List<Double> runeCostBase() {
        return runeCostBase;
    }

    /** Capacity Cost added for each Rank above 1 (1). */
    public double runeCostPerRank() {
        return runeCostPerRank;
    }

    /** Player Capacity at Account Level 0 (5). */
    public int playerCapacityBase() {
        return playerCapacityBase;
    }

    /** Player Capacity gained per Account Level (1). */
    public int playerCapacityPerLevel() {
        return playerCapacityPerLevel;
    }

    /** Highest Player Capacity (40). */
    public int playerCapacityMax() {
        return playerCapacityMax;
    }

    /** Odds boost per source Rarity, lowest first: an entry weighs base x boost ^ (its Rarity index). */
    public List<Double> rewardsRarityBoost() {
        return rewardsRarityBoost;
    }

    /** How many times a source of each Rarity rolls a loot table, lowest first. */
    public List<Integer> rewardsRollsByRarity() {
        return rewardsRollsByRarity;
    }

    /** The Jobs and drop weights of the Runes ({@code rune-drops}). */
    public RuneDropConfig runeDrops() {
        return runeDrops;
    }

    /** Chance that a Job-bound Rune roll picks that Job's Runes (0.6). */
    public double rewardsJobBias() {
        return rewardsJobBias;
    }

    /** Most Reroll Tokens a player can hold. */
    public int questMaxRerollTokens() {
        return questMaxRerollTokens;
    }

    /** Job XP a completed Quest gives, lowest Tier first. */
    public List<Double> questRewardJobXp() {
        return questRewardJobXp;
    }

    /** Account XP bonus a completed Quest gives, lowest Tier first. */
    public List<Double> questRewardAccountXp() {
        return questRewardAccountXp;
    }

    /** Quest Tier draw weight gained per Job Level (can be negative), lowest Tier first. */
    public List<Double> questTierWeightPerLevel() {
        return questTierWeightPerLevel;
    }

    private static Map<Material, Double> readBlockXp(ConfigurationSection s, Logger log) {
        ConfigurationSection section = s.getConfigurationSection(BLOCK_XP);
        if (section == null) {
            log.severe("Config '" + BLOCK_XP + "' is missing. No block gives Job XP.");
            return Map.of();
        }
        Map<Material, Double> out = new LinkedHashMap<>();
        for (String name : section.getKeys(false)) {
            Material material = Material.getMaterial(name);
            if (material == null) {
                log.severe("Config '" + BLOCK_XP + "." + name + "' is not a block name. Entry skipped.");
                continue;
            }
            Object raw = section.get(name);
            if (!(raw instanceof Number n) || !Double.isFinite(n.doubleValue()) || n.doubleValue() <= 0) {
                log.severe("Config '" + BLOCK_XP + "." + name + "' must be a number greater than 0, got '" + raw
                        + "'. Entry skipped.");
                continue;
            }
            out.put(material, n.doubleValue());
        }
        return out;
    }

    /** A whole number from 0 to 1,000,000. */
    private static int readCount(ConfigurationSection s, Logger log, String path) {
        int fallback = (int) BundledConfig.number(path);
        if (!s.contains(path, true)) {
            log.severe("Config '" + path + "' is missing. Using the bundled value " + fallback + ".");
            return fallback;
        }
        Object raw = s.get(path);
        if (!(raw instanceof Number n)
                || n.doubleValue() != Math.rint(n.doubleValue())
                || n.doubleValue() < 0
                || n.doubleValue() > 1_000_000) {
            log.severe("Config '" + path + "' must be a whole number from 0 to 1000000, got '" + raw
                    + "'. Using the bundled value " + fallback + ".");
            return fallback;
        }
        return n.intValue();
    }

    private static double readPositive(ConfigurationSection s, Logger log, String path) {
        double fallback = BundledConfig.number(path);
        if (!s.contains(path, true)) {
            log.severe("Config '" + path + "' is missing. Using the bundled value " + fallback + ".");
            return fallback;
        }
        Object raw = s.get(path);
        if (!(raw instanceof Number n)) {
            log.severe("Config '" + path + "' must be a number, got '" + raw + "'. Using the bundled value " + fallback + ".");
            return fallback;
        }
        double value = n.doubleValue();
        if (!Double.isFinite(value) || value <= 0) {
            log.severe("Config '" + path + "' must be greater than 0, got " + value + ". Using the bundled value "
                    + fallback + ".");
            return fallback;
        }
        return value;
    }

    private static List<Double> readList(
            ConfigurationSection s, Logger log, String path, boolean positive) {
        List<Double> fallback = BundledConfig.numbers(path);
        if (!s.contains(path, true)) {
            log.severe("Config '" + path + "' is missing. Using the bundled value " + fallback + ".");
            return fallback;
        }
        List<?> raw = s.getList(path);
        if (raw == null || raw.size() != QUEST_TIER_COUNT) {
            log.severe("Config '" + path + "' must be a list of " + QUEST_TIER_COUNT + " numbers, got '"
                    + s.get(path) + "'. Using the bundled value " + fallback + ".");
            return fallback;
        }
        List<Double> out = new ArrayList<>();
        for (Object item : raw) {
            if (!(item instanceof Number n)
                    || !Double.isFinite(n.doubleValue())
                    || (positive && n.doubleValue() <= 0)) {
                log.severe("Config '" + path + "' must only hold "
                        + (positive ? "numbers greater than 0" : "finite numbers") + ", got '" + item
                        + "'. Using the bundled value " + fallback + ".");
                return fallback;
            }
            out.add(n.doubleValue());
        }
        return out;
    }
}

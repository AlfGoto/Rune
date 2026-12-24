package com.alfgoto.rune.foundations.config;

import static org.junit.jupiter.api.Assertions.*;

import com.alfgoto.rune.text.Rarity;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class RuneConfigTest {

    private final List<String> errors = new ArrayList<>();
    private final Logger logger = Logger.getAnonymousLogger();

    RuneConfigTest() {
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord r) {
                if (r.getLevel() == Level.SEVERE) {
                    errors.add(r.getMessage());
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
    }

    private RuneConfig load(String yaml) throws Exception {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.loadFromString(yaml);
        return RuneConfig.load(cfg, logger);
    }

    @Test
    void validConfigIsReadWithoutErrors() throws Exception {
        RuneConfig c = load("""
                jobs:
                  level-curve:
                    base: 40
                    exponent: 1.5
                  bonemeal-multiplier: 0.5
                  block-xp:
                    STONE: 2
                account:
                  level-curve:
                    base: 100
                    exponent: 1.1
                capacity:
                  rune-cost:
                    base: [1, 2, 3, 5, 8]
                    per-rank: 1
                    cursed: 2
                  player:
                    base: 5
                    per-account-level: 1
                    max: 40
                quests:
                  tier-multipliers: [1, 2, 3, 4, 6]
                  tier-min-levels: [1, 2, 3, 4, 5]
                  tier-weights:
                    base: [1, 2, 3, 4, 5]
                    per-level: [-1, 0, 1, 2, 3]
                  max-reroll-tokens: 5
                  reward-job-xp: [1, 2, 3, 4, 5]
                  reward-account-xp: [5, 4, 3, 2, 1]
                rewards:
                  rarity-boost: [1, 2, 3, 4, 5]
                  rolls-by-rarity: [1, 2, 3, 4, 5.4]
                  job-bias: 0.25
                tools:
                  speed-by-tier: [1, 2, 3.5]
                  epic-speed: 9
                  shovel-damage-by-tier: [3.5, 4.5, 5.5]
                  epic-shovel-damage: 6.5
                  shovel-attack-speed: 1.0
                  hoe-damage: 1.0
                  hoe-attack-speed-by-tier: [2.0, 3.0, 4.0]
                  sword-damage-by-tier: [5, 6, 7]
                  epic-sword-damage: 8
                  dagger-damage-factor: 0.45
                  sword-attack-speed: 1.6
                  dagger-attack-speed: 3.2
                  dagger-move-speed: 10
                  axe-damage: 7
                  axe-attack-speed: 0.9
                  bow-damage-by-rarity: [6, 7, 8, 9, 10]
                  crossbow-damage-by-rarity: [10, 11, 12]
                  bow-attack-speed: 1.0
                  crossbow-attack-speed: 0.8
                  wand-damage-by-rarity: [4, 5, 6, 7, 8]
                  wand-attack-speed-by-rarity: [1.0, 1.25, 1.5, 1.75, 2.0]
                  trident-damage: 9
                  trident-throw-damage: 8
                  trident-attack-speed: 1.1
                  durability-by-tier: [10, 20, 30]
                  epic-durability: 40
                  slots-by-rarity: [2, 3, 4, 5, 6]
                  capacity-by-rarity: [1, 2, 3, 4, 5]
                  mastery:
                    pickaxe-actions: 100
                    axe-actions: 200
                    hoe-actions: 400
                    shovel-actions: 800
                    weapon-kills: 90
                    rod-catches: 60
                    max-bonus: 0.5
                  copper:
                    blocks-per-stage: 150
                    speed: 24
                  momentum:
                    speed: 40
                    max-blocks: 8
                    reset-seconds: 1.5
                    capacity-modifier: -3
                armor:
                  defense:
                    helmet: [1, 1, 1, 1, 9]
                    chestplate: [3, 5, 6, 8, 8]
                    leggings: [2, 4, 5, 6, 6]
                    boots: [1, 1, 2, 3, 3]
                  durability:
                    helmet: [55, 165, 165, 363, 407]
                    chestplate: [80, 240, 240, 528, 592]
                    leggings: [75, 225, 225, 495, 555]
                    boots: [65, 195, 195, 429, 481]
                  toughness-by-rarity: [0, 0, 1, 2, 4]
                vanilla-overrides:
                  book-cache-rarity: uncommon
                runes:
                  speed:
                    efficiency:
                      per-rank: 9
                      max-rank: 4
                caches:
                  drop-percent-per-xp: 0.05
                  drop-rarity: common
                  milestones:
                    5: common
                  epic-every: 5
                  legendary-every: 25
                unlock-tree:
                  max-level: 50
                blueprints:
                  milestones:
                    mining:
                      22: briseroc
                cache-loot: []
                structure-loot:
                  - {table: "minecraft:chests/ancient_city", item: warden_pickaxe, chance: 0.01, job: mining, min-level: 25}
                """);
        assertEquals(9, c.speedRunes().efficiencyPerRank());
        assertEquals(4, c.speedRunes().efficiencyMaxRank());
        assertEquals(List.of(1, 1, 1, 1, 9), c.armor().defenseByRarity().get("helmet"));
        assertEquals(List.of(0.0, 0.0, 1.0, 2.0, 4.0), c.armor().toughnessByRarity());
        assertEquals(100, c.tools().pickaxeMasteryActions());
        assertEquals(200, c.tools().axeMasteryActions());
        assertEquals(400, c.tools().hoeMasteryActions());
        assertEquals(800, c.tools().shovelMasteryActions());
        assertEquals(90, c.tools().weaponMasteryKills());
        assertEquals(60, c.tools().rodMasteryCatches());
        assertEquals(0.5, c.tools().masteryMaxBonus());
        assertEquals(new TraitConfig(150, 24, 40, 8, 1.5, -3), c.traits());
        assertEquals(List.of(1.0, 2.0, 3.5), c.tools().speedByTier());
        assertEquals(9, c.tools().epicSpeed());
        assertEquals(List.of(10, 20, 30), c.tools().durabilityByTier());
        assertEquals(40, c.tools().epicDurability());
        assertEquals(List.of(2, 3, 4, 5, 6), c.tools().slotsByRarity());
        assertEquals(List.of(1, 2, 3, 4, 5), c.tools().capacityByRarity());
        assertEquals(5, c.questMaxRerollTokens());
        assertEquals(java.util.List.of(1.0, 2.0, 3.0, 4.0, 5.0), c.questRewardJobXp());
        assertEquals(java.util.List.of(5.0, 4.0, 3.0, 2.0, 1.0), c.questRewardAccountXp());
        assertEquals(List.of(1.0, 2.0, 3.0, 4.0, 5.0), c.rewardsRarityBoost());
        assertEquals(List.of(1, 2, 3, 4, 5), c.rewardsRollsByRarity());
        assertEquals(0.25, c.rewardsJobBias());
        assertEquals(List.of(1.0, 2.0, 3.0, 5.0, 8.0), c.runeCostBase());
        assertEquals(1, c.runeCostPerRank());
        assertEquals(List.of(1.0, 2.0, 3.0, 4.0, 5.0), c.questTierMinLevels());
        assertEquals(List.of(1.0, 2.0, 3.0, 4.0, 5.0), c.questTierWeightBase());
        assertEquals(List.of(-1.0, 0.0, 1.0, 2.0, 3.0), c.questTierWeightPerLevel());
        assertEquals(40, c.levelCurveBase());
        assertEquals(1.5, c.levelCurveExponent());
        assertEquals(0.5, c.bonemealXpMultiplier());
        assertEquals(java.util.Map.of(org.bukkit.Material.STONE, 2.0), c.blockXp());
        assertEquals(100, c.accountCurveBase());
        assertEquals(1.1, c.accountCurveExponent());
        assertEquals(List.of(1.0, 2.0, 3.0, 4.0, 6.0), c.questTierMultipliers());
        assertTrue(errors.isEmpty());
    }

    @Test
    void shippedDefaultConfigIsValid() throws Exception {
        try (var in = getClass().getResourceAsStream("/config.yml")) {
            assertNotNull(in);
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(new InputStreamReader(in));
            RuneConfig c = RuneConfig.load(cfg, logger);
            assertTrue(errors.isEmpty(), errors.toString());
            assertEquals(RuneConfig.defaults().questTierMultipliers(), c.questTierMultipliers());
            assertEquals(50 * Math.pow(10, 1.3), c.xpToNextLevel(10), 1e-9);
            assertEquals(0.25, c.bonemealXpMultiplier());
            assertEquals(CacheConfig.defaults(), c.caches());
        }
    }

    @Test
    void badCacheValuesLogAndFallBack() throws Exception {
        RuneConfig c = load("""
                caches:
                  drop-percent-per-xp: -1
                  milestones:
                    5: mythic
                    x: rare
                    10: uncommon
                  epic-every: 2.5
                  drop-rarity: mythic
                """);
        assertEquals(0.05, c.caches().dropPercentPerXp());
        assertEquals(java.util.Map.of(10, "uncommon"), c.caches().milestones());
        assertEquals("common", c.caches().dropRarity());
        assertEquals(5, c.caches().epicEvery());
        assertEquals(25, c.caches().legendaryEvery());
        assertFalse(errors.isEmpty());
    }

    @Test
    void badValuesLogAndFallBack() throws Exception {
        RuneConfig c = load("""
                jobs:
                  level-curve:
                    base: -5
                    exponent: banana
                  bonemeal-multiplier: 0.25
                  block-xp:
                    STONE: 1
                account:
                  level-curve:
                    base: 200
                    exponent: 1.3
                capacity:
                  rune-cost:
                    base: [1, 2, 3, 5, 8]
                    per-rank: 1
                    cursed: 2
                  player:
                    base: 5
                    per-account-level: 1
                    max: 40
                quests:
                  tier-multipliers: [1, 2]
                  tier-min-levels: [1, 1, 1, 15, 25]
                  tier-weights:
                    base: [100, 60, 30, 10, 5]
                    per-level: [-2, 0, 1, 1.5, 1.5]
                  max-reroll-tokens: 3
                  reward-job-xp: [50, 75, 100, 150, 250]
                  reward-account-xp: [25, 40, 50, 75, 125]
                rewards:
                  rarity-boost: [1, 1.5, 2, 3, 4]
                  rolls-by-rarity: [1, 1, 2, 2, 3]
                  job-bias: 0.6
                tools:
                  speed-by-tier: [4, 6, 8]
                  epic-speed: 12
                  shovel-damage-by-tier: [3.5, 4.5, 5.5]
                  epic-shovel-damage: 6.5
                  shovel-attack-speed: 1.0
                  hoe-damage: 1.0
                  hoe-attack-speed-by-tier: [2.0, 3.0, 4.0]
                  sword-damage-by-tier: [5, 6, 7]
                  epic-sword-damage: 8
                  dagger-damage-factor: 0.45
                  sword-attack-speed: 1.6
                  dagger-attack-speed: 3.2
                  dagger-move-speed: 10
                  axe-damage: 7
                  axe-attack-speed: 0.9
                  bow-damage-by-rarity: [6, 7, 8, 9, 10]
                  crossbow-damage-by-rarity: [10, 11, 12]
                  bow-attack-speed: 1.0
                  crossbow-attack-speed: 0.8
                  wand-damage-by-rarity: [4, 5, 6, 7, 8]
                  wand-attack-speed-by-rarity: [1.0, 1.25, 1.5, 1.75, 2.0]
                  trident-damage: 9
                  trident-throw-damage: 8
                  trident-attack-speed: 1.1
                  durability-by-tier: [131, 250, 1561]
                  epic-durability: 2031
                  slots-by-rarity: [1, 2, 3, 4, 5]
                  capacity-by-rarity: [3, 6, 10, 14, 18]
                  mastery:
                    pickaxe-actions: 500
                    axe-actions: 1000
                    hoe-actions: 2000
                    shovel-actions: 5000
                    weapon-kills: 300
                    rod-catches: 200
                    max-bonus: 0.75
                  copper:
                    blocks-per-stage: 300
                    speed: 30
                  momentum:
                    speed: 50
                    max-blocks: 10
                    reset-seconds: 2
                    capacity-modifier: -2
                armor:
                  defense:
                    helmet: [1, 2, 2, 3, 3]
                    chestplate: [3, 5, 6, 8, 8]
                    leggings: [2, 4, 5, 6, 6]
                    boots: [1, 1, 2, 3, 3]
                  durability:
                    helmet: [55, 165, 165, 363, 407]
                    chestplate: [80, 240, 240, 528, 592]
                    leggings: [75, 225, 225, 495, 555]
                    boots: [65, 195, 195, 429, 481]
                  toughness-by-rarity: [0, 0, 0, 2, 3]
                vanilla-overrides:
                  book-cache-rarity: uncommon
                runes:
                  speed:
                    efficiency:
                      per-rank: 8
                      max-rank: 5
                caches:
                  drop-percent-per-xp: 0.05
                  drop-rarity: common
                  milestones:
                    5: common
                  epic-every: 5
                  legendary-every: 25
                unlock-tree:
                  max-level: 50
                blueprints:
                  milestones:
                    mining:
                      22: briseroc
                cache-loot: []
                structure-loot:
                  - {table: "minecraft:chests/ancient_city", item: warden_pickaxe, chance: 0.01, job: mining, min-level: 25}
                """);
        assertEquals(50, c.levelCurveBase());
        assertEquals(1.3, c.levelCurveExponent());
        assertEquals(RuneConfig.defaults().questTierMultipliers(), c.questTierMultipliers());
        assertEquals(3, errors.size());
        assertTrue(errors.get(0).contains("jobs.level-curve.base"));
        assertTrue(errors.get(1).contains("jobs.level-curve.exponent"));
        assertTrue(errors.get(2).contains("quests.tier-multipliers"));
    }

    @Test
    void missingValuesLogAndFallBack() throws Exception {
        RuneConfig c = load("");
        assertEquals(83, errors.size()); // 81 values + structure-loot + cache-loot
        assertTrue(errors.stream().anyMatch(e -> e.contains("vanilla-overrides.book-cache-rarity")));
        assertEquals(TraitConfig.defaults(), c.traits());
        assertEquals(5, c.playerCapacityBase());
        assertEquals(1, c.playerCapacityPerLevel());
        assertEquals(40, c.playerCapacityMax());
        assertEquals(RuneConfig.defaults().runeCostBase(), c.runeCostBase());
        assertEquals(1, c.runeCostPerRank());
        assertTrue(c.blockXp().isEmpty());
        assertEquals(0.25, c.bonemealXpMultiplier());
        assertEquals(3, c.questMaxRerollTokens());
        assertEquals(50, c.levelCurveBase());
        assertEquals(200, c.accountCurveBase());
        assertEquals(1.3, c.accountCurveExponent());
    }

    @Test
    void jobBiasAboveOneFallsBack() throws Exception {
        RuneConfig c = load("""
                rewards:
                  job-bias: 1.5
                """);
        assertEquals(0.6, c.rewardsJobBias());
        assertTrue(errors.stream().anyMatch(e -> e.contains("rewards.job-bias")));
    }

    @Test
    void bookCacheRarityDefaultsToUncommonAndRejectsUnknownValues() throws Exception {
        assertEquals(Rarity.UNCOMMON, RuneConfig.defaults().bookCacheRarity());
        assertEquals(
                Rarity.EPIC,
                load("""
                vanilla-overrides:
                  book-cache-rarity: epic
                """).bookCacheRarity());
        RuneConfig bad = load("""
                vanilla-overrides:
                  book-cache-rarity: shiny
                """);
        assertEquals(Rarity.UNCOMMON, bad.bookCacheRarity());
        assertTrue(errors.stream().anyMatch(e -> e.contains("vanilla-overrides.book-cache-rarity")));
    }

    @Test
    void badBlockXpEntriesAreSkippedAndLogged() throws Exception {
        RuneConfig c = load("""
                jobs:
                  block-xp:
                    STONE: 1
                    NOT_A_BLOCK: 3
                    DIRT: -1
                    SAND: banana
                """);
        assertEquals(java.util.Map.of(org.bukkit.Material.STONE, 1.0), c.blockXp());
        assertTrue(errors.stream().anyMatch(e -> e.contains("NOT_A_BLOCK")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("DIRT")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("SAND")));
    }

    @Test
    void badTierEntryFallsBack() throws Exception {
        RuneConfig c = load("""
                jobs:
                  level-curve:
                    base: 50
                    exponent: 1.3
                  bonemeal-multiplier: 0.25
                  block-xp:
                    STONE: 1
                account:
                  level-curve:
                    base: 200
                    exponent: 1.3
                capacity:
                  rune-cost:
                    base: [1, 2, 3, 5, 8]
                    per-rank: 1
                    cursed: 2
                  player:
                    base: 5
                    per-account-level: 1
                    max: 40
                quests:
                  tier-multipliers: [1, 1.5, 0, 3, 5]
                  tier-min-levels: [1, 1, 1, 15, 25]
                  tier-weights:
                    base: [100, 60, 30, 10, 5]
                    per-level: [-2, 0, 1, 1.5, 1.5]
                  max-reroll-tokens: 3
                  reward-job-xp: [50, 75, 100, 150, 250]
                  reward-account-xp: [25, 40, 50, 75, 125]
                rewards:
                  rarity-boost: [1, 1.5, 2, 3, 4]
                  rolls-by-rarity: [1, 1, 2, 2, 3]
                  job-bias: 0.6
                tools:
                  speed-by-tier: [4, 6, 8]
                  epic-speed: 12
                  shovel-damage-by-tier: [3.5, 4.5, 5.5]
                  epic-shovel-damage: 6.5
                  shovel-attack-speed: 1.0
                  hoe-damage: 1.0
                  hoe-attack-speed-by-tier: [2.0, 3.0, 4.0]
                  sword-damage-by-tier: [5, 6, 7]
                  epic-sword-damage: 8
                  dagger-damage-factor: 0.45
                  sword-attack-speed: 1.6
                  dagger-attack-speed: 3.2
                  dagger-move-speed: 10
                  axe-damage: 7
                  axe-attack-speed: 0.9
                  bow-damage-by-rarity: [6, 7, 8, 9, 10]
                  crossbow-damage-by-rarity: [10, 11, 12]
                  bow-attack-speed: 1.0
                  crossbow-attack-speed: 0.8
                  wand-damage-by-rarity: [4, 5, 6, 7, 8]
                  wand-attack-speed-by-rarity: [1.0, 1.25, 1.5, 1.75, 2.0]
                  trident-damage: 9
                  trident-throw-damage: 8
                  trident-attack-speed: 1.1
                  durability-by-tier: [131, 250, 1561]
                  epic-durability: 2031
                  slots-by-rarity: [1, 2, 3, 4, 5]
                  capacity-by-rarity: [3, 6, 10, 14, 18]
                  mastery:
                    pickaxe-actions: 500
                    axe-actions: 1000
                    hoe-actions: 2000
                    shovel-actions: 5000
                    weapon-kills: 300
                    rod-catches: 200
                    max-bonus: 0.75
                  copper:
                    blocks-per-stage: 300
                    speed: 30
                  momentum:
                    speed: 50
                    max-blocks: 10
                    reset-seconds: 2
                    capacity-modifier: -2
                armor:
                  defense:
                    helmet: [1, 2, 2, 3, 3]
                    chestplate: [3, 5, 6, 8, 8]
                    leggings: [2, 4, 5, 6, 6]
                    boots: [1, 1, 2, 3, 3]
                  durability:
                    helmet: [55, 165, 165, 363, 407]
                    chestplate: [80, 240, 240, 528, 592]
                    leggings: [75, 225, 225, 495, 555]
                    boots: [65, 195, 195, 429, 481]
                  toughness-by-rarity: [0, 0, 0, 2, 3]
                vanilla-overrides:
                  book-cache-rarity: uncommon
                runes:
                  speed:
                    efficiency:
                      per-rank: 8
                      max-rank: 5
                caches:
                  drop-percent-per-xp: 0.05
                  drop-rarity: common
                  milestones:
                    5: common
                  epic-every: 5
                  legendary-every: 25
                unlock-tree:
                  max-level: 50
                blueprints:
                  milestones:
                    mining:
                      22: briseroc
                cache-loot: []
                structure-loot:
                  - {table: "minecraft:chests/ancient_city", item: warden_pickaxe, chance: 0.01, job: mining, min-level: 25}
                """);
        assertEquals(1, errors.size());
        assertEquals(RuneConfig.defaults().questTierMultipliers(), c.questTierMultipliers());
    }

    @Test
    void badArmorValuesLogAndFallBack() throws Exception {
        RuneConfig c = load("""
                armor:
                  defense:
                    helmet: [1, 2, 2, 3]
                    chestplate: [3, 5, 6, 8, -1]
                  durability:
                    helmet: [55, 165, 165, 363, 0]
                  toughness-by-rarity: [0, 0, 0, 2, banana]
                """);
        assertEquals(ArmorConfig.defaults(), c.armor());
        assertTrue(errors.stream().anyMatch(e -> e.contains("armor.defense.helmet")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("armor.defense.chestplate")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("armor.durability.helmet")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("armor.toughness-by-rarity")));
    }

    @Test
    void badToolValuesLogAndFallBack() throws Exception {
        RuneConfig c = load("""
                tools:
                  speed-by-tier: [4, 6]
                  epic-speed: banana
                  durability-by-tier: [131, 250.5, 1561]
                  epic-durability: 2031
                  slots-by-rarity: [1, 2, 3, 4, 0]
                  capacity-by-rarity: [3, 6, 10, 14, 18]
                """);
        assertEquals(ToolConfig.defaults(), c.tools());
        assertTrue(errors.stream().anyMatch(e -> e.contains("tools.speed-by-tier")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("tools.epic-speed")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("tools.durability-by-tier")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("tools.slots-by-rarity")));
    }
}

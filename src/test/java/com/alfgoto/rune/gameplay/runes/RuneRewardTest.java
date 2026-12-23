package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.text.Rarity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class RuneRewardTest {

    private static final Job MINING = Job.builder("mining").build();
    private static final Job WOODCUTTING = Job.builder("woodcutting").build();

    private ServerMock server;
    private RuneRegistry runes;
    private RuneRegistry shippedRunes;
    private JobRegistry jobs;
    private final RuneConfig config = RuneConfig.defaults();
    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        shippedRunes = plugin.context().get(RuneRegistry.class);
        jobs = plugin.context().get(JobRegistry.class);
        runes = new RuneRegistry(plugin, new ItemRegistry(plugin), new CapacityCost(config));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void add(String id, Rarity rarity, Job job) {
        Effect<?> effect = Effect.named("fx_" + id);
        runes.register(new Rune(
                new RuneItem(id, rarity, Material.PAPER, "test_rune"), effect.with(5, 5), Set.of(Fit.PLAYER), job));
    }

    private String rolled(RuneReward reward, RollContext context, Random random) {
        PlayerMock player = server.addPlayer();
        Drop drop = reward.roll(context, random);
        drop.give(player);
        ItemStack stack = player.getInventory().getItem(0);
        return runes.of(stack).orElseThrow().id();
    }

    @Test
    void testRunesAreNeverPicked() {
        add("test_rune", Rarity.RARE, null);
        add("test_mining", Rarity.RARE, MINING);
        RuneReward reward = new RuneReward(runes, config, Rarity.RARE);
        assertFalse(reward.available(RollContext.of(id, Rarity.COMMON)));
        assertFalse(reward.available(new RollContext(id, Rarity.COMMON, "mining")));

        add("general", Rarity.RARE, null);
        Random random = new Random(3);
        for (int i = 0; i < 50; i++) {
            assertEquals("general", rolled(reward, new RollContext(id, Rarity.COMMON, "mining"), random));
        }
    }

    @Test
    void farmingCachePicksFarmingRunes60PercentAndGeneralRunes40Percent() {
        Job farming = Job.builder("farming").build();
        add("farm_rune", Rarity.RARE, farming);
        add("general", Rarity.RARE, null);
        add("mining_rune", Rarity.RARE, MINING);
        RuneReward reward = new RuneReward(runes, config, Rarity.RARE);
        Random random = new Random(11);
        int farm = 0;
        int n = 2000;
        for (int i = 0; i < n; i++) {
            String picked = rolled(reward, new RollContext(id, Rarity.COMMON, "farming"), random);
            assertTrue(picked.equals("farm_rune") || picked.equals("general"), picked); // never another Job's Rune
            if (picked.equals("farm_rune")) {
                farm++;
            }
        }
        assertEquals(0.6, farm / (double) n, 0.05);
    }

    @Test
    void dropGivesTheRuneAtRankOne() {
        add("general", Rarity.RARE, null);
        PlayerMock player = server.addPlayer();
        Drop drop = new RuneReward(runes, config, Rarity.RARE).roll(RollContext.of(id, Rarity.COMMON), new Random(1));
        drop.give(player);
        ItemStack stack = player.getInventory().getItem(0);
        assertEquals("general", runes.of(stack).orElseThrow().id());
        assertEquals(1, runes.rankOf(stack));
    }

    @Test
    void aJobLeansTowardsItsRunesSixtyPercentOfTheTime() {
        add("general", Rarity.RARE, null);
        add("mining_rune", Rarity.RARE, MINING);
        add("wood_rune", Rarity.RARE, WOODCUTTING);
        RuneReward reward = new RuneReward(runes, config, Rarity.RARE);
        RollContext context = new RollContext(id, Rarity.COMMON, "mining");
        Random random = new Random(5);
        int mining = 0;
        int n = 10_000;
        for (int i = 0; i < n; i++) {
            String picked = reward.roll(context, random).describe().toString();
            assertFalse(picked.contains("wood_rune"), "another Job's Rune must never drop");
            if (picked.contains("mining_rune")) {
                mining++;
            }
        }
        assertEquals(0.6, mining / (double) n, 0.02);
    }

    @Test
    void withoutAJobOnlyGeneralRunesDrop() {
        add("general", Rarity.RARE, null);
        add("mining_rune", Rarity.RARE, MINING);
        RuneReward reward = new RuneReward(runes, config, Rarity.RARE);
        Random random = new Random(2);
        for (int i = 0; i < 200; i++) {
            assertEquals("general", rolled(reward, RollContext.of(id, Rarity.COMMON), random));
        }
    }

    @Test
    void anEmptyPoolFallsBackToTheOtherPool() {
        add("general_epic", Rarity.EPIC, null);
        add("mining_rare", Rarity.RARE, MINING);
        Random random = new Random(3);
        RollContext mining = new RollContext(id, Rarity.COMMON, "mining");
        // The Job pool has no Epic: always the general Epic.
        RuneReward epic = new RuneReward(runes, config, Rarity.EPIC);
        for (int i = 0; i < 100; i++) {
            assertEquals("general_epic", rolled(epic, mining, random));
        }
        // The general pool has no Rare: always the Job's Rare, whatever the bias.
        RuneReward rare = new RuneReward(runes, config, Rarity.RARE);
        for (int i = 0; i < 100; i++) {
            assertEquals("mining_rare", rolled(rare, mining, random));
        }
    }

    @Test
    void whenBothPoolsAreEmptyItStepsDownOneRarity() {
        add("common_rune", Rarity.COMMON, null);
        add("rare_rune", Rarity.RARE, null);
        RollContext context = RollContext.of(id, Rarity.COMMON);
        Random random = new Random(4);
        // Legendary and Epic have no Rune: steps down to Rare, not to Common.
        assertEquals("rare_rune", rolled(new RuneReward(runes, config, Rarity.LEGENDARY), context, random));
        // Uncommon has no Rune: steps down to Common.
        assertEquals("common_rune", rolled(new RuneReward(runes, config, Rarity.UNCOMMON), context, random));
    }

    @Test
    void notAvailableWhenNoRuneIsFoundAtAnyRarity() {
        RuneReward reward = new RuneReward(runes, config, Rarity.LEGENDARY);
        assertFalse(reward.available(RollContext.of(id, Rarity.COMMON)));
        add("epic_rune", Rarity.EPIC, null);
        assertTrue(reward.available(RollContext.of(id, Rarity.COMMON)));
    }

    @Test
    void aJobRuneOnlyCountsWithThatJobInTheContext() {
        add("mining_legendary", Rarity.LEGENDARY, MINING);
        RuneReward reward = new RuneReward(runes, config, Rarity.LEGENDARY);
        assertFalse(reward.available(RollContext.of(id, Rarity.COMMON)));
        assertFalse(reward.available(new RollContext(id, Rarity.COMMON, "woodcutting")));
        assertTrue(reward.available(new RollContext(id, Rarity.COMMON, "mining")));
    }

    /** How often each Rune comes out of {@code n} rolls of the shipped Runes. */
    private Map<String, Integer> shipped(Rarity rarity, String job, int n) {
        RuneReward reward = new RuneReward(shippedRunes, config, rarity);
        Map<String, Integer> count = new HashMap<>();
        Random random = new Random(7);
        for (int i = 0; i < n; i++) {
            ItemStack stack = reward.roll(new RollContext(id, rarity, job), random).icon();
            count.merge(shippedRunes.of(stack).orElseThrow().id(), 1, Integer::sum);
        }
        return count;
    }

    @Test
    void aCombatCacheGivesSwordRunesAndNeverAToolRune() {
        var common = shipped(Rarity.COMMON, "combat", 2000);
        assertTrue(common.getOrDefault("damage", 0) > common.getOrDefault("efficiency", 0), common.toString());
        var uncommon = shipped(Rarity.UNCOMMON, "combat", 2000);
        assertTrue(uncommon.containsKey("blade_orbit"));
        assertFalse(uncommon.containsKey("plow"));
        assertFalse(uncommon.containsKey("leaf_fall"));
    }

    @Test
    void theRunesWantedOnEveryItemDropMoreOften() {
        var uncommon = shipped(Rarity.UNCOMMON, "combat", 4000);
        assertTrue(uncommon.getOrDefault("unbreaking", 0) > 2 * uncommon.getOrDefault("fortune", 0), uncommon.toString());
    }

    /** Fishing Milestone Caches roll here (not through {@code anyJob}), and Fishing has no Rune of its own. */
    @Test
    void aLegendaryFishingCacheStillGivesALegendary() {
        var legendary = shipped(Rarity.LEGENDARY, "fishing", 50);
        assertFalse(legendary.isEmpty());
        for (String rune : legendary.keySet()) {
            assertEquals(Rarity.LEGENDARY, shippedRunes.get(rune).rarity(), rune);
        }
    }

    @Test
    void theConfigOnlyNamesRealJobs() {
        Set<String> named = new HashSet<>();
        config.runeDrops().jobsByRune().values().forEach(named::addAll);
        assertFalse(named.isEmpty());
        for (String job : named) {
            assertTrue(jobs.registry().contains(job), job);
        }
    }

    @Test
    void theConfigOnlyNamesRealRunes() {
        var drops = config.runeDrops();
        assertFalse(drops.jobsByRune().isEmpty());
        assertFalse(drops.weights().isEmpty());
        Set<String> named = new HashSet<>(drops.jobsByRune().keySet());
        named.addAll(drops.weights().keySet());
        for (String rune : named) {
            assertTrue(shippedRunes.obtainable().stream().anyMatch(r -> r.id().equals(rune)), rune);
        }
    }
}

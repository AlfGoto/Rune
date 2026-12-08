package com.alfgoto.rune.content.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.jobs.BlockActions;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class CoreBlockActionsTest {

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static String job(Material material) {
        return CoreBlockActions.jobIdOf(material).orElse("none");
    }

    @Test
    void pickaxeBlocksBelongToMining() {
        assertEquals("mining", job(Material.STONE));
        assertEquals("mining", job(Material.DIAMOND_ORE));
        assertEquals("mining", job(Material.DEEPSLATE_GOLD_ORE));
    }

    @Test
    void theBlockDecidesTheJobNotTheTool() {
        // A log is Woodcutting whatever breaks it; stone is Mining whatever breaks it.
        assertEquals("woodcutting", job(Material.OAK_LOG));
        assertEquals("mining", job(Material.STONE));
    }

    @Test
    void axeBlocksBelongToWoodcutting() {
        assertEquals("woodcutting", job(Material.BIRCH_LOG));
        assertEquals("woodcutting", job(Material.CRIMSON_STEM));
        assertEquals("woodcutting", job(Material.MANGROVE_ROOTS));
    }

    @Test
    void leavesAndWartBlocksAreWoodcuttingAdditions() {
        assertEquals("woodcutting", job(Material.OAK_LEAVES));
        assertEquals("woodcutting", job(Material.NETHER_WART_BLOCK));
        assertEquals("woodcutting", job(Material.WARPED_WART_BLOCK));
        assertEquals("woodcutting", job(Material.SHROOMLIGHT));
    }

    @Test
    void ageCropsGoToFarming() {
        for (Material crop : List.of(
                Material.WHEAT,
                Material.CARROTS,
                Material.POTATOES,
                Material.BEETROOTS,
                Material.NETHER_WART,
                Material.TORCHFLOWER,
                Material.PITCHER_PLANT)) {
            assertEquals("farming", job(crop));
        }
    }

    @Test
    void axeCropsGoToFarmingAndBeesToRanching() {
        assertEquals("farming", job(Material.PUMPKIN));
        assertEquals("farming", job(Material.MELON));
        assertEquals("farming", job(Material.COCOA));
        assertEquals("farming", job(Material.BAMBOO));
        assertEquals("ranching", job(Material.BEE_NEST));
        assertEquals("ranching", job(Material.BEEHIVE));
    }

    @Test
    void shovelBlocksBelongToExcavation() {
        assertEquals("excavation", job(Material.DIRT));
        assertEquals("excavation", job(Material.SAND));
    }

    /** The shipped config.yml, read with a logger that records errors (a wrong block name is an error). */
    private static RuneConfig shippedConfig(List<String> errors) throws Exception {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override
            public void publish(LogRecord r) {
                if (r.getLevel() == Level.SEVERE) {
                    errors.add(r.getMessage());
                }
            }

            @Override
            public void flush() {}

            @Override
            public void close() {}
        });
        try (var in = CoreBlockActionsTest.class.getResourceAsStream("/config.yml")) {
            assertNotNull(in);
            return RuneConfig.load(YamlConfiguration.loadConfiguration(new InputStreamReader(in)), logger);
        }
    }

    private static BlockActions shippedActions() throws Exception {
        JobRegistry jobs = new JobRegistry();
        BlockActions actions = new BlockActions();
        CoreJobs.registerAll(jobs);
        CoreBlockActions.registerAll(actions, jobs, shippedConfig(new ArrayList<>()).blockXp());
        return actions;
    }

    private static double xp(BlockActions actions, Material material) {
        return actions.get(material).orElseThrow().xp();
    }

    @Test
    void everyShippedBlockNameIsARealBlock() throws Exception {
        List<String> errors = new ArrayList<>();
        RuneConfig config = shippedConfig(errors);
        assertTrue(errors.isEmpty(), errors.toString());
        assertFalse(config.blockXp().isEmpty());
    }

    @Test
    void xpValuesFollowTheDocs() throws Exception {
        BlockActions actions = shippedActions();
        assertEquals(0.2, xp(actions, Material.STONE));
        assertEquals(0.05, xp(actions, Material.NETHERRACK));
        assertEquals(0.3, xp(actions, Material.DEEPSLATE));
        assertEquals(0.4, xp(actions, Material.END_STONE));
        assertEquals(30, xp(actions, Material.DIAMOND_ORE));
        assertEquals(37.5, xp(actions, Material.DEEPSLATE_DIAMOND_ORE));
        assertEquals(6, xp(actions, Material.OBSIDIAN));
        assertEquals(6, xp(actions, Material.WAXED_OXIDIZED_CUT_COPPER));
        assertEquals(3, xp(actions, Material.OAK_LOG));
        assertEquals(3, xp(actions, Material.STRIPPED_OAK_WOOD));
        assertEquals(4, xp(actions, Material.CHERRY_LOG));
        assertEquals(5, xp(actions, Material.PALE_OAK_LOG));
        assertEquals(0.1, xp(actions, Material.OAK_LEAVES));
        assertEquals(0.05, xp(actions, Material.VINE));
        assertEquals(20, xp(actions, Material.CREAKING_HEART));
    }

    @Test
    void woodcuttingTableFollowsTheDocs() throws Exception {
        BlockActions actions = shippedActions();
        Map<Material, Double> table = new LinkedHashMap<>();
        table.put(Material.VINE, 0.05);
        table.put(Material.OAK_LEAVES, 0.1);
        table.put(Material.AZALEA_LEAVES, 0.1);
        table.put(Material.NETHER_WART_BLOCK, 0.1);
        table.put(Material.WARPED_WART_BLOCK, 0.1);
        table.put(Material.GLOW_LICHEN, 0.1);
        table.put(Material.OAK_PLANKS, 0.5);
        table.put(Material.BIG_DRIPLEAF, 0.5);
        table.put(Material.MANGROVE_ROOTS, 0.5);
        table.put(Material.RED_MUSHROOM_BLOCK, 1.0);
        table.put(Material.BROWN_MUSHROOM_BLOCK, 1.0);
        table.put(Material.SHROOMLIGHT, 1.0);
        table.put(Material.MUSHROOM_STEM, 2.0);
        table.put(Material.CHORUS_PLANT, 2.0);
        table.put(Material.MANGROVE_LOG, 3.0);
        table.put(Material.STRIPPED_DARK_OAK_WOOD, 3.0);
        table.put(Material.CHERRY_LOG, 4.0);
        table.put(Material.CRIMSON_STEM, 4.0);
        table.put(Material.STRIPPED_WARPED_HYPHAE, 4.0);
        table.put(Material.CHORUS_FLOWER, 4.0);
        table.put(Material.PALE_OAK_LOG, 5.0);
        table.put(Material.CREAKING_HEART, 20.0);
        table.forEach((material, xp) -> {
            assertSame(CoreJobs.WOODCUTTING, actions.get(material).orElseThrow().job(), material.name());
            assertEquals(xp, xp(actions, material), material.name());
        });
        assertEquals(0.8, CoreJobs.WOODCUTTING.accountRate());
    }

    @Test
    void excavationTableFollowsTheDocs() throws Exception {
        BlockActions actions = shippedActions();
        Map<Material, Double> table = new LinkedHashMap<>();
        for (Material m : List.of(Material.DIRT, Material.COARSE_DIRT, Material.ROOTED_DIRT)) {
            table.put(m, 0.1);
        }
        table.put(Material.GRASS_BLOCK, 0.3);
        table.put(Material.SNOW, 0.02);
        for (Material m : List.of(
                Material.SAND, Material.RED_SAND, Material.GRAVEL, Material.MUD, Material.SNOW_BLOCK,
                Material.SOUL_SAND, Material.SOUL_SOIL, Material.MUDDY_MANGROVE_ROOTS)) {
            table.put(m, 0.2);
        }
        table.put(Material.PODZOL, 0.4);
        table.put(Material.MYCELIUM, 0.4);
        table.put(Material.CLAY, 3.0);
        table.forEach((material, xp) -> {
            assertSame(CoreJobs.EXCAVATION, actions.get(material).orElseThrow().job(), material.name());
            assertEquals(xp, xp(actions, material), material.name());
        });
        assertEquals(0.7, CoreJobs.EXCAVATION.accountRate());
    }

    @Test
    void cropsAndBeeBlocksGiveNoWoodcuttingXp() throws Exception {
        BlockActions actions = shippedActions();
        for (Material material : List.of(Material.CARVED_PUMPKIN, Material.BEE_NEST, Material.BEEHIVE)) {
            assertFalse(actions.get(material).isPresent(), material.name());
        }
    }

    @Test
    void stemFruitsAndStackingPlantsGiveFarmingXp() throws Exception {
        BlockActions actions = shippedActions();
        Map<Material, Double> table = Map.of(
                Material.PUMPKIN, 1.0,
                Material.MELON, 1.0,
                Material.SUGAR_CANE, 1.0,
                Material.CACTUS, 1.0,
                Material.BAMBOO, 0.5,
                Material.KELP, 0.5,
                Material.KELP_PLANT, 0.5);
        table.forEach((material, xp) -> {
            assertSame(CoreJobs.FARMING, actions.get(material).orElseThrow().job(), material.name());
            assertEquals(xp, xp(actions, material), material.name());
        });
    }

    @Test
    void everyRowOfTheFarmingTableGivesItsXpToFarming() throws Exception {
        BlockActions actions = shippedActions();
        Map<Material, Double> table = Map.of(
                Material.BEETROOTS, 0.5,
                Material.WHEAT, 1.0,
                Material.CARROTS, 1.0,
                Material.POTATOES, 1.0,
                Material.NETHER_WART, 1.5,
                Material.COCOA, 0.5,
                Material.TORCHFLOWER, 0.5,
                Material.PITCHER_PLANT, 1.0);
        table.forEach((material, xp) -> {
            assertSame(CoreJobs.FARMING, actions.get(material).orElseThrow().job(), material.name());
            assertEquals(xp, xp(actions, material), material.name());
        });
        assertEquals(1.0, CoreJobs.FARMING.accountRate());
    }

    @Test
    void everyRowOfTheMiningTableGivesItsXpToMining() throws Exception {
        BlockActions actions = shippedActions();
        Map<Material, Double> table = Map.ofEntries(
                Map.entry(Material.NETHERRACK, 0.05),
                Map.entry(Material.STONE, 0.2),
                Map.entry(Material.GRANITE, 0.2),
                Map.entry(Material.DIORITE, 0.2),
                Map.entry(Material.ANDESITE, 0.2),
                Map.entry(Material.TUFF, 0.2),
                Map.entry(Material.DEEPSLATE, 0.3),
                Map.entry(Material.END_STONE, 0.4),
                Map.entry(Material.COAL_ORE, 4.0),
                Map.entry(Material.COPPER_ORE, 4.0),
                Map.entry(Material.NETHER_GOLD_ORE, 4.0),
                Map.entry(Material.NETHER_QUARTZ_ORE, 5.0),
                Map.entry(Material.AMETHYST_CLUSTER, 5.0),
                Map.entry(Material.COPPER_BLOCK, 6.0),
                Map.entry(Material.WAXED_OXIDIZED_COPPER_TRAPDOOR, 6.0),
                Map.entry(Material.OBSIDIAN, 6.0),
                Map.entry(Material.IRON_ORE, 8.0),
                Map.entry(Material.REDSTONE_ORE, 8.0),
                Map.entry(Material.LAPIS_ORE, 8.0),
                Map.entry(Material.GOLD_ORE, 12.0),
                Map.entry(Material.GILDED_BLACKSTONE, 15.0),
                Map.entry(Material.RAW_IRON_BLOCK, 20.0),
                Map.entry(Material.RAW_COPPER_BLOCK, 20.0),
                Map.entry(Material.RAW_GOLD_BLOCK, 20.0),
                Map.entry(Material.DIAMOND_ORE, 30.0),
                Map.entry(Material.EMERALD_ORE, 40.0),
                Map.entry(Material.ANCIENT_DEBRIS, 60.0),
                Map.entry(Material.GOLD_BLOCK, 100.0),
                // Deepslate ores: x1.25
                Map.entry(Material.DEEPSLATE_COAL_ORE, 5.0),
                Map.entry(Material.DEEPSLATE_COPPER_ORE, 5.0),
                Map.entry(Material.DEEPSLATE_IRON_ORE, 10.0),
                Map.entry(Material.DEEPSLATE_REDSTONE_ORE, 10.0),
                Map.entry(Material.DEEPSLATE_LAPIS_ORE, 10.0),
                Map.entry(Material.DEEPSLATE_GOLD_ORE, 15.0),
                Map.entry(Material.DEEPSLATE_DIAMOND_ORE, 37.5),
                Map.entry(Material.DEEPSLATE_EMERALD_ORE, 50.0));
        table.forEach((material, expected) -> {
            var action = actions.get(material).orElseThrow(() -> new AssertionError(material + " has no XP"));
            assertEquals(expected, action.xp(), material.name());
            assertSame(CoreJobs.MINING, action.job(), material.name());
        });
        assertEquals(1.0, CoreJobs.MINING.accountRate());
    }

    @Test
    void blocksWithoutAConfiguredValueGiveNothing() throws Exception {
        BlockActions actions = shippedActions();
        assertFalse(actions.get(Material.FURNACE).isPresent());
        assertFalse(actions.get(Material.SUSPICIOUS_SAND).isPresent());
        assertFalse(actions.get(Material.SUSPICIOUS_GRAVEL).isPresent());
    }

    @Test
    void onlyBlocksOfRegisteredJobsGetAnAction() {
        JobRegistry jobs = new JobRegistry();
        BlockActions actions = new BlockActions();
        CoreJobs.registerAll(jobs);
        CoreBlockActions.registerAll(
                actions,
                jobs,
                Map.of(
                        Material.IRON_ORE, 8.0,
                        Material.OAK_LEAVES, 0.1,
                        Material.PUMPKIN, 1.0,
                        Material.BEEHIVE, 1.0,
                        Material.DIRT, 1.0));

        assertSame(CoreJobs.MINING, actions.get(Material.IRON_ORE).orElseThrow().job());
        assertSame(CoreJobs.WOODCUTTING, actions.get(Material.OAK_LEAVES).orElseThrow().job());
        assertSame(CoreJobs.FARMING, actions.get(Material.PUMPKIN).orElseThrow().job());
        assertEquals(Optional.empty(), actions.get(Material.BEEHIVE)); // Ranching does not exist yet
        assertSame(CoreJobs.EXCAVATION, actions.get(Material.DIRT).orElseThrow().job());
    }
}

package com.alfgoto.rune.gameplay.finds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.BlockOrigin;
import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.TreeFelled;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.text.Rarity;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.block.data.Ageable;
import org.bukkit.event.block.LeavesDecayEvent;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Find drop engine: chance, stable pre-decided roll, x0.25 for area blocks, placed blocks, config. */
class FindsTest {

    private static final UUID WORLD = new UUID(1234, 5678);

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private ItemRegistry items;
    private BlockTracker tracker;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        MockBukkit.getMock().getScheduler().performOneTick();
        world = server.addSimpleWorld("finds");
        items = plugin.context().get(ItemRegistry.class);
        tracker = plugin.context().get(BlockTracker.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private long dropsOver(int blocks, double chance) {
        long drops = 0;
        for (int i = 0; i < blocks; i++) {
            if (FindRoll.drops(WORLD, i, 64, -i, "ancient_bone", chance)) {
                drops++;
            }
        }
        return drops;
    }

    @Test
    void theRollIsStableAndInRange() {
        for (int i = 0; i < 1000; i++) {
            double roll = FindRoll.value(WORLD, i, 70, 3 * i, "seashell");
            assertTrue(roll >= 0 && roll < 1);
            assertEquals(roll, FindRoll.value(WORLD, i, 70, 3 * i, "seashell"));
        }
        assertFalse(FindRoll.value(WORLD, 1, 2, 3, "seashell") == FindRoll.value(WORLD, 1, 2, 3, "ancient_bone"));
        assertFalse(FindRoll.value(WORLD, 1, 2, 3, "seashell")
                == FindRoll.value(new UUID(9, 9), 1, 2, 3, "seashell"));
    }

    @Test
    void theChanceIsRespected() {
        long drops = dropsOver(200_000, 0.005);
        assertTrue(drops > 800 && drops < 1200, "1/200 of 200000 is about 1000, got " + drops);
    }

    @Test
    void areaBlocksRollAtAQuarter() {
        double area = plugin.getConfig().getDouble("finds.area-multiplier");
        assertEquals(0.25, area);
        long full = dropsOver(200_000, FindRoll.chance(0.05, 1, 1));
        long quarter = dropsOver(200_000, FindRoll.chance(0.05, 1, area));
        assertTrue(quarter < full);
        assertEquals(0.25, (double) quarter / full, 0.03);
        // Same hash: a block that drops at x0.25 also drops at full chance.
        for (int i = 0; i < 20_000; i++) {
            if (FindRoll.drops(WORLD, i, 64, i, "ancient_bone", 0.05 * area)) {
                assertTrue(FindRoll.drops(WORLD, i, 64, i, "ancient_bone", 0.05));
            }
        }
    }

    @Test
    void findChanceIsAMultiplier() {
        assertEquals(1, FindChance.multiplier(0));
        assertEquals(1.5, FindChance.multiplier(50));
        assertEquals(0, FindChance.multiplier(-500));
        assertEquals(0.015, FindRoll.chance(0.005, FindChance.multiplier(200), 1), 1e-12);
    }

    @Test
    void theConfigDefinesAllFourFinds() {
        var finds = plugin.context().get(FindRegistry.class);
        assertTrue(items.find("ancient_bone").isPresent());
        assertTrue(items.find("seashell").isPresent());
        assertEquals(1, finds.candidates(Material.DIRT, "plains", 64).size());
        assertEquals(2, finds.candidates(Material.GRAVEL, "river", 64).size());
        assertEquals(1, finds.candidates(Material.GRAVEL, "plains", 64).size());
        assertTrue(items.find("raw_nugget").isPresent());
        assertTrue(items.find("truffle").isPresent());
        assertEquals(1, finds.candidates(Material.PODZOL, "taiga", 64).size());
        assertEquals(1, finds.candidates(Material.PODZOL, "dark_forest", 64).size());
        assertTrue(finds.candidates(Material.PODZOL, "plains", 64).isEmpty());
        assertEquals(0.005, finds.candidates(Material.DIRT, "plains", 64).getFirst().chance());
        assertEquals(1, finds.candidates(Material.SAND, "beach", 64).size());
        assertEquals(1, finds.candidates(Material.SAND, "warm_ocean", 64).size());
        var fulgurite = finds.candidates(Material.SAND, "desert", 64);
        assertEquals(1, fulgurite.size());
        assertTrue(fulgurite.getFirst().thunderstorm());
        assertEquals(1, finds.candidates(Material.RED_SAND, "badlands", 64).size());
        assertTrue(finds.candidates(Material.SAND, "plains", 64).isEmpty());
        assertEquals(1, finds.candidates(Material.SOUL_SAND, "nether_wastes", 64).size());
        assertEquals(1, finds.candidates(Material.SOUL_SOIL, "soul_sand_valley", 64).size());
        assertEquals(0.0001, finds.candidates(Material.SOUL_SAND, "soul_sand_valley", 64).getFirst().chance());
        assertTrue(items.find("fulgurite").isPresent());
        assertTrue(items.find("crystallized_soul").isPresent());
        assertTrue(finds.candidates(Material.DIRT, "beach", 64).stream().noneMatch(d -> d.id().equals("seashell")));
        assertTrue(finds.candidates(Material.STONE, "plains", 64).isEmpty());
    }

    @Test
    void theRareFindsDropOnlyInTheirPlace() {
        var finds = plugin.context().get(FindRegistry.class);
        for (String id : new String[] {"amber", "frost_crystal", "fossil"}) {
            assertTrue(items.find(id).isPresent(), id);
        }
        assertTrue(has(finds, Material.DIRT, "jungle", 64, "amber"));
        assertTrue(has(finds, Material.PODZOL, "bamboo_jungle", 64, "amber"));
        assertFalse(has(finds, Material.DIRT, "plains", 64, "amber"));
        assertFalse(has(finds, Material.SAND, "jungle", 64, "amber"));
        assertTrue(has(finds, Material.SNOW_BLOCK, "frozen_peaks", 200, "frost_crystal"));
        assertFalse(has(finds, Material.SNOW_BLOCK, "snowy_plains", 64, "frost_crystal"));
        assertTrue(has(finds, Material.GRAVEL, "plains", -1, "fossil"));
        assertTrue(has(finds, Material.CLAY, "river", -40, "fossil"));
        assertFalse(has(finds, Material.GRAVEL, "plains", 0, "fossil"));
        assertFalse(has(finds, Material.CLAY, "river", 60, "fossil"));
    }

    private static boolean has(FindRegistry finds, Material block, String biome, int y, String id) {
        return finds.candidates(block, biome, y).stream().anyMatch(d -> d.id().equals(id));
    }

    // --- the listener, with a Find that always drops ---

    private FindDropListener listener(FindRegistry registry, FindSettings settings) {
        FindChance chance = new FindChance(plugin.context().get(ActiveEffects.class));
        FindEngine engine = new FindEngine(
                registry,
                items,
                chance,
                tracker,
                plugin.context().get(JobProgress.class),
                settings,
                server.getPluginManager());
        return new FindDropListener(engine, plugin.context().get(Triggers.class)::snapshot);
    }

    private FindDropListener listener(double areaMultiplier) {
        FindRegistry registry = new FindRegistry();
        registry.register(new FindDef("ancient_bone", 1, Set.of(Material.DIRT), Set.of()));
        return listener(registry, FindSettings.of(areaMultiplier));
    }

    private long droppedBones() {
        return world.getEntitiesByClass(Item.class).stream()
                .filter(i -> items.of(i.getItemStack()).map(r -> r.id().equals("ancient_bone")).orElse(false))
                .count();
    }

    private Block dirt(int x) {
        Block block = world.getBlockAt(x, 10, 0);
        block.setType(Material.DIRT);
        return block;
    }

    private void dig(FindDropListener listener, Block block, BreakCause cause) {
        listener.onBreak(new RuneBlockBreakEvent(player, block, cause, new ItemStack(Material.AIR)));
    }

    @Test
    void aNaturalBlockDropsTheFindWithTheRightItem() {
        dig(listener(0.25), dirt(0), BreakCause.TOOL);
        assertEquals(1, droppedBones());
    }

    @Test
    void theSameBlockGivesTheSameAnswerTwice() {
        FindRegistry registry = new FindRegistry();
        registry.register(new FindDef("ancient_bone", 0.5, Set.of(Material.DIRT), Set.of()));
        FindDropListener half = listener(registry, FindSettings.of(0.25));
        for (int x = 0; x < 40; x++) {
            Block block = dirt(x);
            long before = droppedBones();
            dig(half, block, BreakCause.TOOL);
            long first = droppedBones() - before;
            block.setType(Material.DIRT); // same natural position, dug again
            dig(half, block, BreakCause.TOOL);
            assertEquals(first, droppedBones() - before - first, "position " + x);
        }
    }

    @Test
    void aThunderstormFindDropsOnlyInAThunderstorm() {
        FindRegistry registry = new FindRegistry();
        registry.register(new FindDef("ancient_bone", 1, Set.of(Material.DIRT), Set.of(), true, Integer.MIN_VALUE, Integer.MAX_VALUE));
        FindDropListener storm = listener(registry, FindSettings.of(0.25));
        world.setThundering(false);
        dig(storm, dirt(0), BreakCause.TOOL);
        assertEquals(0, droppedBones());
        world.setThundering(true);
        dig(storm, dirt(1), BreakCause.TOOL);
        assertEquals(1, droppedBones());
    }

    @Test
    void aPlacedBlockGivesNoFind() {
        Block block = dirt(0);
        BlockOrigin placed = new BlockOrigin(Set.of(BlockTag.PLACED), false);
        listener(0.25).onBreak(
                new RuneBlockBreakEvent(player, block, BreakCause.TOOL, new ItemStack(Material.AIR), placed));
        assertEquals(0, droppedBones());
    }

    @Test
    void aBlockBrokenByAnEffectUsesTheAreaMultiplier() {
        dig(listener(0), dirt(0), BreakCause.EFFECT);
        assertEquals(0, droppedBones());
        dig(listener(1), dirt(1), BreakCause.EFFECT);
        assertEquals(1, droppedBones());
    }

    // --- the sources (D10 to D13) ---

    private FindDropListener sourceListener(FindSource source, Material block, double chance) {
        FindRegistry registry = new FindRegistry();
        registry.register(new FindDef(
                "ancient_bone", chance, Set.of(block), Set.of(), false, Integer.MIN_VALUE, Integer.MAX_VALUE, source, null));
        return listener(registry, FindSettings.of(0.25));
    }

    private Block crop(int x, int age) {
        Block block = world.getBlockAt(x, 10, 0);
        block.setType(Material.WHEAT);
        Ageable data = (Ageable) block.getBlockData();
        data.setAge(age);
        block.setBlockData(data);
        return block;
    }

    private void breakBlock(FindDropListener listener, Block block, BlockOrigin origin) {
        listener.onBreak(
                new RuneBlockBreakEvent(player, block, BreakCause.TOOL, new ItemStack(Material.AIR), origin));
    }

    @Test
    void aNaturalMatureCropCanRollAHarvestFind() {
        breakBlock(sourceListener(FindSource.HARVEST, Material.WHEAT, 1), crop(0, 7), BlockOrigin.NATURAL);
        assertEquals(1, droppedBones());
    }

    @Test
    void aYoungCropGivesNoHarvestFind() {
        BlockOrigin young = new BlockOrigin(Set.of(), false);
        breakBlock(sourceListener(FindSource.HARVEST, Material.WHEAT, 1), crop(0, 3), young);
        assertEquals(0, droppedBones());
    }

    @Test
    void aYoungBoneMealCropGivesNoHarvestFind() {
        BlockOrigin boneMeal = new BlockOrigin(Set.of(BlockTag.GROWN_BONEMEAL), false);
        breakBlock(sourceListener(FindSource.HARVEST, Material.WHEAT, 1), crop(0, 3), boneMeal);
        assertEquals(0, droppedBones());
    }

    @Test
    void aBoneMealCropRollsAtAQuarter() {
        BlockOrigin boneMeal = new BlockOrigin(Set.of(BlockTag.GROWN_BONEMEAL), false);
        FindDropListener half = sourceListener(FindSource.HARVEST, Material.WHEAT, 0.5);
        long natural = 0;
        long boosted = 0;
        for (int x = 0; x < 2000; x++) {
            long before = droppedBones();
            breakBlock(half, crop(x, 7), BlockOrigin.NATURAL);
            natural += droppedBones() - before;
            before = droppedBones();
            breakBlock(half, crop(x, 7), boneMeal);
            boosted += droppedBones() - before;
        }
        assertTrue(natural > 800 && natural < 1200, "natural " + natural);
        // the same positions: a bone-meal drop is always a natural drop that also won the x0.25 chance
        assertTrue(boosted < natural * 0.4 && boosted > natural * 0.1, "bone meal " + boosted + " natural " + natural);
    }

    @Test
    void aFelledTreeRollsOncePerTree() {
        FindDropListener listener = sourceListener(FindSource.FELLED_TREE, Material.OAK_LOG, 1);
        Block base = world.getBlockAt(0, 10, 0);
        base.setType(Material.OAK_LOG);
        // breaking the log is not a Felled Tree: only the event rolls
        breakBlock(listener, base, BlockOrigin.NATURAL);
        assertEquals(0, droppedBones());
        listener.onTreeFelled(new TreeFelled(player, base, new ItemStack(Material.AIR), List.of(base)));
        assertEquals(1, droppedBones());
    }

    @Test
    void theWoodcuttingFindsAreConfiguredAndCannotBePlacedOrPlanted() {
        var finds = plugin.context().get(FindRegistry.class);
        var log = finds.candidates(FindSource.FELLED_TREE, Material.OAK_LOG, "plains", 64);
        assertEquals(1, log.size());
        assertEquals("golden_log", log.getFirst().id());
        assertEquals(CoreJobs.WOODCUTTING, log.getFirst().job());
        assertTrue(log.getFirst().chance() <= 0.001);
        assertTrue(finds.candidates(FindSource.BLOCK, Material.OAK_LOG, "plains", 64).isEmpty());
        var sapling = finds.candidates(FindSource.LEAVES, Material.OAK_LEAVES, "plains", 64);
        assertEquals(1, sapling.size());
        assertEquals("golden_sapling", sapling.getFirst().id());
        assertEquals(CoreJobs.WOODCUTTING, sapling.getFirst().job());
        assertTrue(sapling.getFirst().chance() <= 0.001);
        // Paper is neither a block nor a seed: it can be neither placed nor planted
        for (String id : new String[] {"golden_log", "golden_sapling"}) {
            Material material = items.find(id).orElseThrow().material();
            assertEquals(Material.PAPER, material);
            assertFalse(material.isBlock());
        }
    }

    @Test
    void aLeavesFindCanDropOnDecay() {
        FindDropListener listener = sourceListener(FindSource.LEAVES, Material.OAK_LEAVES, 1);
        Block leaves = world.getBlockAt(0, 10, 0);
        leaves.setType(Material.OAK_LEAVES);
        listener.onDecay(new LeavesDecayEvent(leaves));
        assertEquals(1, droppedBones());
    }

    @Test
    void aLeavesFindCanDropWhenAPlayerBreaksTheLeaf() {
        FindDropListener listener = sourceListener(FindSource.LEAVES, Material.OAK_LEAVES, 1);
        Block leaves = world.getBlockAt(0, 10, 0);
        leaves.setType(Material.OAK_LEAVES);
        breakBlock(listener, leaves, BlockOrigin.NATURAL);
        assertEquals(1, droppedBones());
    }

    @Test
    void aPlacedLeafGivesNoFindOnDecay() {
        FindDropListener listener = sourceListener(FindSource.LEAVES, Material.OAK_LEAVES, 1);
        Block leaves = world.getBlockAt(0, 10, 0);
        leaves.setType(Material.OAK_LEAVES);
        tracker.add(leaves, BlockTag.PLACED);
        listener.onDecay(new LeavesDecayEvent(leaves));
        assertEquals(0, droppedBones());
    }

    @Test
    void shippedConfigGivesBonusXpOnlyToExcavation() throws Exception {
        YamlConfiguration yaml = new YamlConfiguration();
        try (var in = getClass().getClassLoader().getResourceAsStream("config/finds.yml")) {
            yaml.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        }
        FindSettings settings = FindSettings.from(yaml.getConfigurationSection("finds"));
        for (Rarity rarity : Rarity.values()) {
            assertTrue(settings.bonusXp("excavation", rarity) > 0, "excavation " + rarity);
            assertEquals(0, settings.bonusXp(CoreJobs.MINING.id(), rarity));
            assertEquals(0, settings.bonusXp(CoreJobs.WOODCUTTING.id(), rarity));
            assertEquals(0, settings.bonusXp(CoreJobs.FARMING.id(), rarity));
        }
    }

    @Test
    void bonusXpIsPerJobAndOffByDefault() {
        FindRegistry registry = new FindRegistry();
        registry.register(new FindDef(
                "ancient_bone", 1, Set.of(Material.DIRT), Set.of(), false, Integer.MIN_VALUE, Integer.MAX_VALUE,
                FindSource.BLOCK, CoreJobs.EXCAVATION));
        var progress = plugin.context().get(JobProgress.class);
        double before = progress.jobXp(player.getUniqueId(), CoreJobs.EXCAVATION);
        dig(listener(registry, FindSettings.of(0.25)), dirt(0), BreakCause.TOOL);
        assertEquals(before, progress.jobXp(player.getUniqueId(), CoreJobs.EXCAVATION));
        dig(listener(registry, FindSettings.withBonusXp(0.25, "excavation", 10)), dirt(1), BreakCause.TOOL);
        assertEquals(before + 10, progress.jobXp(player.getUniqueId(), CoreJobs.EXCAVATION));
    }
}

package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.woodcutting.BoomerangExtras;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.block.BlockMock;
import org.mockbukkit.mockbukkit.entity.ItemDisplayMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.Coordinate;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Multishot on a thrown weapon: N extra copies, and which blocks or mobs they go for. */
class BoomerangMultishotTest {

    private ServerMock server;
    private RunePlugin plugin;
    private World world;
    private PlayerMock player;
    private int thrown;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = passableAwareWorld();
        // The join listeners (resource pack) need more than MockBukkit has.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = server.addPlayer();
    }

    /** MockBukkit lacks {@code isPassable} and {@code isPreferredTool}: here only air is passable, all is harvestable. */
    private World passableAwareWorld() {
        WorldMock mock = new WorldMock() {
            private final Map<Coordinate, BlockMock> own = new HashMap<>();

            @Override
            public BlockMock createBlock(Coordinate c) {
                return own.computeIfAbsent(c, at -> new BlockMock(Material.AIR, new Location(this, at.x, at.y, at.z)) {
                    @Override
                    public boolean isPassable() {
                        return getType() == Material.AIR;
                    }

                    @Override
                    public boolean isPreferredTool(ItemStack tool) {
                        return true;
                    }
                });
            }

            /** The thrown tools: MockBukkit's display lacks some setters, so they are counted here. */
            @Override
            public Entity spawnEntity(Location at, EntityType type) {
                thrown++;
                return new ItemDisplayMock(server, UUID.randomUUID()) {
                    @Override
                    public void setBillboard(Display.Billboard billboard) {}

                    @Override
                    public void setTeleportDuration(int duration) {}
                };
            }

            @Override
            public Collection<GeneratedStructure> getStructures(int x, int z) {
                return List.of(); // Place Quests ask on every break
            }
        };
        server.addWorld(mock);
        return mock;
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** A solid 5x5x5 of stone around (0, 20, 0), with an iron ore in the middle. */
    private Block oreInStone() {
        for (int x = -2; x <= 2; x++) {
            for (int y = 18; y <= 22; y++) {
                for (int z = -2; z <= 2; z++) {
                    world.getBlockAt(x, y, z).setType(Material.STONE);
                }
            }
        }
        Block ore = world.getBlockAt(0, 20, 0);
        ore.setType(Material.IRON_ORE);
        return ore;
    }

    /** Right-clicks with a Rare pickaxe holding {@code runeIds} (Multishot at {@code rank}), looking at the ore. */
    private void throwAtTheOre(int rank, String... runeIds) {
        oreInStone();
        for (int x = -5; x < -2; x++) {
            world.getBlockAt(x, 20, 0).setType(Material.AIR);
        }
        Location at = new Location(world, -4.5, 20.5 - player.getEyeHeight(), 0.5);
        at.setDirection(new Vector(1, 0, 0));
        player.teleport(at);
        ItemStack pick = plugin.context().get(ItemRegistry.class).create(
                plugin.context().get(ItemRegistry.class).register(RuneItem.tool(
                        "throw_pick", Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        ToolLoadout loadout = plugin.context().get(ToolLoadout.class);
        for (String id : runeIds) {
            assertEquals(
                    ToolLoadout.Result.INSTALLED,
                    loadout.install(pick, plugin.context().get(RuneRegistry.class).get(id), id.equals("boomerang") ? 1 : rank));
        }
        player.getInventory().setItemInMainHand(pick);
        server.getPluginManager().callEvent(new PlayerInteractEvent(
                player, Action.RIGHT_CLICK_AIR, pick, null, BlockFace.SELF, EquipmentSlot.HAND));
    }

    private long holes() {
        long holes = 0;
        for (int x = -2; x <= 2; x++) {
            for (int y = 18; y <= 22; y++) {
                for (int z = -2; z <= 2; z++) {
                    holes += world.getBlockAt(x, y, z).getType() == Material.AIR ? 1 : 0;
                }
            }
        }
        return holes;
    }

    @Test
    void oneThrowWithMultishotRank2SendsTwoExtraPickaxesThatBreakBlocks() {
        throwAtTheOre(2, "boomerang", "multishot");
        assertEquals(3, thrown);
        assertEquals(3, holes());
    }

    @Test
    void boomerangAloneThrowsOnce() {
        throwAtTheOre(0, "boomerang");
        assertEquals(1, thrown);
        assertEquals(1, holes());
    }

    @Test
    void multishotAloneOnAPickaxeDoesNothing() {
        throwAtTheOre(2, "multishot");
        assertEquals(0, thrown);
        assertEquals(0, holes());
    }

    @Test
    void multishotFitsEverythingBoomerangFits() {
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        assertTrue(runes.get("multishot").fits().containsAll(runes.get("boomerang").fits()));
        assertTrue(runes.get("multishot").fits().contains(Fit.BOW_LIKE));
        assertFalse(runes.get("multishot").isActive());
    }

    @Test
    void rankNSendsNExtraCopiesAtDifferentBlocks() {
        Block ore = oreInStone();
        for (int rank = 0; rank <= 6; rank++) {
            List<Block> extras = BoomerangExtras.blocksAround(ore, rank, 2, b -> true);
            assertEquals(rank, extras.size());
            assertEquals(rank, Set.copyOf(extras).size());
            assertFalse(extras.contains(ore));
        }
    }

    @Test
    void theTargetsTypeComesFirstThenTheNearestBlocks() {
        Block ore = oreInStone();
        Block far = world.getBlockAt(2, 20, 0);
        far.setType(Material.IRON_ORE);
        List<Block> extras = BoomerangExtras.blocksAround(ore, 3, 2, b -> true);
        assertEquals(far, extras.getFirst());
        for (Block block : extras.subList(1, 3)) {
            assertEquals(1, Math.round(block.getLocation().distance(ore.getLocation())));
        }
    }

    @Test
    void fewerBreakableBlocksMeanFewerCopies() {
        Block ore = oreInStone();
        Block only = world.getBlockAt(1, 20, 0);
        assertEquals(List.of(only), BoomerangExtras.blocksAround(ore, 5, 2, only::equals));
    }

    @Test
    void extraCopiesOnlyBreakNaturalBlocksMadeForTheTool() {
        BlockTracker tracker = plugin.context().get(BlockTracker.class);
        ItemStack pickaxe = new ItemStack(Material.IRON_PICKAXE);
        Block block = world.getBlockAt(0, 30, 0);
        block.setType(Material.STONE);
        assertTrue(BoomerangExtras.isExtraTarget(block, pickaxe, tracker, b -> true));
        assertFalse(BoomerangExtras.isExtraTarget(block, pickaxe, tracker, b -> false));
        assertFalse(BoomerangExtras.isExtraTarget(block, new ItemStack(Material.IRON_SHOVEL), tracker, b -> true));
        tracker.add(block, BlockTag.PLACED);
        assertFalse(BoomerangExtras.isExtraTarget(block, pickaxe, tracker, b -> true));
        tracker.remove(block, BlockTag.PLACED);
        for (Material material : List.of(Material.BEDROCK, Material.DIRT, Material.FURNACE, Material.SPAWNER)) {
            block.setType(material);
            assertFalse(BoomerangExtras.isExtraTarget(block, pickaxe, tracker, b -> true), material.name());
        }
    }

    @Test
    void swordCopiesAimAtTheMobsAroundThenFanOut() {
        var copies = BoomerangExtras.mobCopies(4, List.of("a", "b"), 20);
        assertEquals(4, copies.size());
        assertEquals("a", copies.get(0).aim());
        assertEquals("b", copies.get(1).aim());
        assertNull(copies.get(2).aim());
        assertNull(copies.get(3).aim());
        assertEquals(20, copies.get(2).yawOffset(), 1e-9);
        assertEquals(-20, copies.get(3).yawOffset(), 1e-9);
        assertTrue(BoomerangExtras.mobCopies(0, List.of("a"), 20).isEmpty());
    }

    @Test
    void theThrowIsOverOnlyWhenEveryCopyIsBack() {
        List<String> done = new ArrayList<>();
        Runnable back = BoomerangExtras.afterAll(3, () -> done.add("done"));
        back.run();
        back.run();
        assertTrue(done.isEmpty());
        back.run();
        assertEquals(1, done.size());
    }
}

package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.Shotgun;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Shotgun Rune (docs/cursed-runes/shotgun.md). */
class ShotgunTest {

    private static final Shotgun.Numbers NUMBERS = new Shotgun.Numbers(4, 3, 40, 15, 30, 15, 24);

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private final List<EffectUsedEvent> beams = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }

            @Override
            public RayTraceResult rayTraceBlocks(
                    Location start, Vector direction, double range, FluidCollisionMode fluids, boolean passable) {
                return null;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        player.teleport(new Location(world, 0, 64, 0));
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onEffect(EffectUsedEvent event) {
                if (event.effectId().startsWith("wand_laser_")) {
                    beams.add(event);
                }
            }
        }, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ToolLoadout.Result install(String tool, String rune, int rank, ItemStack[] out) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack stack = items.create(items.get(tool), 1);
        out[0] = stack;
        return plugin.context().get(ToolLoadout.class).install(stack, plugin.context().get(RuneRegistry.class).get(rune), rank);
    }

    private void shoot(String wand, Object... runesAndRanks) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack stack = items.create(items.get(wand), 1);
        for (int i = 0; i < runesAndRanks.length; i += 2) {
            var rune = plugin.context().get(RuneRegistry.class).get((String) runesAndRanks[i]);
            assertEquals(
                    ToolLoadout.Result.INSTALLED,
                    plugin.context().get(ToolLoadout.class).install(stack, rune, (int) runesAndRanks[i + 1]));
        }
        player.getInventory().setItemInMainHand(stack);
        plugin.context().get(ActiveEffects.class).refresh(player);
        server.getPluginManager().callEvent(new PlayerInteractEvent(
                player, Action.RIGHT_CLICK_AIR, stack, null, BlockFace.SELF, EquipmentSlot.HAND));
    }

    @Test
    void beamsRangeAndConeByRank() {
        int[] extra = {4, 7, 10};
        double[] cut = {40, 55, 70};
        double[] cone = {30, 45, 60};
        for (int rank = 1; rank <= 3; rank++) {
            assertEquals(extra[rank - 1], NUMBERS.beamsAt(rank));
            assertEquals(cut[rank - 1], NUMBERS.rangeCutAt(rank), 1e-9);
            assertEquals(cone[rank - 1], NUMBERS.coneAt(rank), 1e-9);
        }
    }

    @Test
    void theConfigHasTheSameNumbers() {
        Shotgun.Numbers config = Shotgun.Numbers.of(plugin.context().config());
        assertEquals(NUMBERS, config);
    }

    @Test
    void atMost24Beams() {
        assertEquals(11, NUMBERS.totalBeams(0, 3));
        assertEquals(24, NUMBERS.totalBeams(30, 3));
        assertEquals(24, NUMBERS.totalBeams(13, 3));
    }

    @Test
    void fitsWandsOnly() {
        ItemStack[] stack = new ItemStack[1];
        assertEquals(ToolLoadout.Result.INSTALLED, install("starfall_wand", "shotgun", 1, stack));
        assertNotEquals(ToolLoadout.Result.INSTALLED, install("test_bow", "shotgun", 1, stack));
        assertNotEquals(ToolLoadout.Result.INSTALLED, install("test_sword", "shotgun", 1, stack));
    }

    @Test
    void worksAloneByRank() {
        shoot("starfall_wand", "shotgun", 1);
        assertEquals(5, beams.size());
    }

    @Test
    void addsUpWithMultishot() {
        shoot("starfall_wand", "shotgun", 1, "multishot", 2);
        assertEquals(7, beams.size());
    }

    @Test
    void theMalusIsAppliedLastAndMultiplies() {
        var config = plugin.context().config();
        var sources = List.of(
                new Stacking.Source(WandsModule.RANGE_EFFECT, 20),
                new Stacking.Source(WandsModule.RANGE_EFFECT, 20),
                new Stacking.Source(Shotgun.EFFECT, 1));
        WandBeams shot = WandBeams.of(config, sources);
        // Bonuses first (40), then -40%: 24, not 40 - 40% of 20.
        assertEquals(24, shot.range(), 1e-9);
        assertEquals(5, shot.scattered());
        assertEquals(15, shot.scatterDegrees(), 1e-9);
        // Without Shotgun nothing changes.
        assertEquals(40, WandBeams.of(config, sources.subList(0, 2)).range(), 1e-9);
        assertEquals(0, WandBeams.of(config, sources.subList(0, 2)).scattered());
        assertEquals(0, Multishot.extra(sources));
        assertTrue(NUMBERS.range(100, 3) < NUMBERS.range(100, 1));
    }

    @Test
    void theConeIsRandomAndInsideItsWidth() {
        var directions = Multishot.randomCone(new Vector(0, 0, 1), 200, 15, new Random(7)::nextDouble);
        for (Vector direction : directions) {
            assertTrue(Math.toDegrees(direction.angle(new Vector(0, 0, 1))) <= 15 + 1e-6);
        }
        assertTrue(directions.stream().anyMatch(d -> Math.toDegrees(d.angle(new Vector(0, 0, 1))) > 10));
        assertNotEquals(directions.get(0), directions.get(1));
    }
}

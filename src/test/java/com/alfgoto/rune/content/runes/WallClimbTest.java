package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.playerrunes.WallHolds;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.generator.BlockPopulator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Wall Climb (docs/jobs/agility/wall-climb.md): when the player gets the fake ladder, and when it goes. */
class WallClimbTest {

    private static final int FLOOR = 99;

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private Climber player;
    private final WallHolds walls = new WallHolds();
    private boolean rune = true;
    private boolean forward = true;
    private boolean water = false;
    /** The wall is to the east of the player: x = 1. */
    private boolean touching = true;
    private WallClimb climb;

    /** Remembers what only this player was sent. */
    private static final class Climber extends PlayerMock {

        final Map<Location, Material> sent = new HashMap<>();
        float fall;

        Climber(ServerMock server) {
            super(server, "Climber");
        }

        @Override
        public void sendBlockChange(Location location, BlockData data) {
            sent.put(location.clone(), data.getMaterial());
        }

        @Override
        public void setFallDistance(float distance) {
            fall = distance;
        }

        /** The heights of the cells that show a vine now. */
        List<Integer> vines() {
            return sent.entrySet().stream()
                    .filter(e -> e.getValue() == Material.VINE)
                    .map(e -> e.getKey().getBlockY())
                    .sorted()
                    .toList();
        }
    }

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // Same setup as MoonJumpTest: the player joins before the plugin, in a world with populators.
        world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = new Climber(server);
        server.addPlayer(player);
        plugin = MockBukkit.load(RunePlugin.class);
        player.setGameMode(GameMode.SURVIVAL);
        world.getBlockAt(0, FLOOR, 0).setType(Material.STONE);
        wall(8);
        stand(FLOOR + 1);
        climb = new WallClimb(
                p -> rune,
                plugin.context().get(PrivateDisplays.class),
                walls,
                new WallClimb.Senses() {
                    @Override
                    public boolean forward(Player p) {
                        return forward;
                    }

                    @Override
                    public boolean inWater(Player p) {
                        return water;
                    }

                    @Override
                    public boolean touches(Player p, BlockFace side) {
                        return touching && side == BlockFace.EAST;
                    }
                },
                Material.VINE.createBlockData(),
                WallClimb.Numbers.read(key -> plugin.context().config().runeNumber(WallClimb.ID, key).orElseThrow()));
        server.getPluginManager().registerEvents(climb, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** A wall of {@code height} blocks standing on the floor level, east of the player. */
    private void wall(int height) {
        for (int i = 0; i < 12; i++) {
            world.getBlockAt(1, FLOOR + 1 + i, 0).setType(i < height ? Material.STONE : Material.AIR);
        }
        world.getBlockAt(1, FLOOR, 0).setType(Material.STONE);
    }

    /** Puts the player at this height, looking east. */
    private void move(double y) {
        player.setLocation(new Location(world, 0.5, y, 0.5, -90, 0));
        player.setOnGround(false);
    }

    private void stand(double y) {
        move(y);
        player.setOnGround(true);
    }

    private int shown() {
        return plugin.context().get(PrivateDisplays.class).count(player.getUniqueId());
    }

    @Test
    void walkingIntoATallWallGivesTheLadder() {
        climb.tick(player);
        assertEquals(List.of(FLOOR + 1), player.vines());
        assertTrue(walls.holding(player));
    }

    @Test
    void theEyesAreNeverInsideAVine() {
        climb.tick(player);
        move(FLOOR + 1.2);
        climb.tick(player);
        // Eyes at 2.82 blocks above the floor: still in the cell above the feet, so it stays empty.
        assertEquals(List.of(FLOOR + 1), player.vines());

        move(FLOOR + 1.5);
        climb.tick(player);
        assertEquals(List.of(FLOOR + 1, FLOOR + 2), player.vines());
    }

    @Test
    void theClimbHasNoLimit() {
        climb.tick(player);
        for (int tick = 1; tick <= 60; tick++) {
            move(FLOOR + 1 + tick * 0.1);
            climb.tick(player);
            assertTrue(walls.holding(player), "tick " + tick);
        }
    }

    @Test
    void lettingGoOfForwardKeepsTheLadderAndTakesNoFallDamage() {
        climb.tick(player);
        move(FLOOR + 4);
        climb.tick(player);
        forward = false;
        player.fall = 3;
        move(FLOOR + 3.85);
        climb.tick(player);
        assertTrue(walls.holding(player));
        assertTrue(player.vines().contains(FLOOR + 3));
        assertEquals(0, player.fall);
    }

    @Test
    void aFastFallStillCountsUntilTheLadderStopsIt() {
        climb.tick(player);
        move(FLOOR + 6);
        climb.tick(player);
        player.fall = 3;
        move(FLOOR + 5);
        climb.tick(player);
        assertEquals(3, player.fall);
        // Vines reach further down, so the player's game finds one.
        assertTrue(player.vines().contains(FLOOR + 1));
    }

    @Test
    void noClimbWithoutTheRune() {
        rune = false;
        climb.tick(player);
        assertEquals(0, shown());
        assertFalse(walls.holding(player));
    }

    @Test
    void noClimbAwayFromAWall() {
        touching = false;
        climb.tick(player);
        move(FLOOR + 2);
        climb.tick(player);
        assertEquals(0, shown());
    }

    @Test
    void noClimbWithoutForwardOrLookingAway() {
        forward = false;
        climb.tick(player);
        assertEquals(0, shown());

        forward = true;
        player.setLocation(new Location(world, 0.5, FLOOR + 1, 0.5, 90, 0));
        climb.tick(player);
        assertEquals(0, shown());
    }

    @Test
    void aSingleBlockIsNotAWall() {
        wall(1);
        climb.tick(player);
        // Jumping at it does not change that.
        move(FLOOR + 1.4);
        climb.tick(player);
        move(FLOOR + 2.2);
        climb.tick(player);
        assertEquals(0, shown());
    }

    @Test
    void jumpingIntoATwoBlockWallClimbsIt() {
        wall(2);
        move(FLOOR + 2.1);
        climb.tick(player);
        assertTrue(walls.holding(player));
    }

    @Test
    void theLadderGoesWhenThePlayerLeavesTheWall() {
        climb.tick(player);
        move(FLOOR + 3);
        climb.tick(player);
        touching = false;
        climb.tick(player);
        assertEquals(0, shown());
        assertEquals(List.of(), player.vines());
        assertFalse(walls.holding(player));
    }

    @Test
    void theLadderEndsAboveTheWall() {
        climb.tick(player);
        move(FLOOR + 9.05);
        touching = false;
        climb.tick(player);
        assertEquals(0, shown());
    }

    @Test
    void theLadderGoesWhenTheChestplateComesOff() {
        climb.tick(player);
        rune = false;
        climb.tick(player);
        assertEquals(0, shown());
        assertEquals(List.of(), player.vines());
    }

    @Test
    void theLadderGoesOnDeath() {
        climb.tick(player);
        player.setHealth(0);
        assertEquals(0, shown());
        assertFalse(walls.holding(player));
    }

    @Test
    void theLadderGoesOnQuit() {
        climb.tick(player);
        player.disconnect();
        assertEquals(0, shown());
        assertFalse(walls.holding(player));
    }

    @Test
    void theLadderGoesOnTeleport() {
        climb.tick(player);
        player.teleport(new Location(world, 20, FLOOR + 1, 20));
        assertEquals(0, shown());
        assertFalse(walls.holding(player));
    }

    @Test
    void noLadderInWater() {
        water = true;
        climb.tick(player);
        assertEquals(0, shown());
    }

    @Test
    void noWingsOnTheWall() {
        climb.tick(player);
        move(FLOOR + 3);
        climb.tick(player);
        EntityToggleGlideEvent event = new EntityToggleGlideEvent(player, true);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }

    @Test
    void theServerNeverKicksAClimberForFlying() {
        climb.tick(player);
        PlayerKickEvent flying = new PlayerKickEvent(
                player, net.kyori.adventure.text.Component.empty(), net.kyori.adventure.text.Component.empty(),
                PlayerKickEvent.Cause.FLYING_PLAYER);
        climb.onKick(flying);
        assertTrue(flying.isCancelled());
    }

    @Test
    void legendaryWithNoRankForChestplatesOnly() {
        Rune wallClimb = plugin.context().get(RuneRegistry.class).get(WallClimb.ID);
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ToolLoadout loadout = plugin.context().get(ToolLoadout.class);
        assertEquals(Rarity.LEGENDARY, wallClimb.item().rarity());
        assertFalse(wallClimb.allowsRank(2));
        assertEquals(Result.DOES_NOT_FIT,
                loadout.install(items.create(items.get("gale_legendary_boots"), 1), wallClimb, 1));
        assertEquals(Result.INSTALLED,
                loadout.install(items.create(items.get("gale_legendary_chestplate"), 1), wallClimb, 1));
    }
}

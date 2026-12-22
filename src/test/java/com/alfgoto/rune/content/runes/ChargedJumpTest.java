package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Charged Jump (docs/jobs/agility.md), with the shipped numbers. */
class ChargedJumpTest {

    /** The height of a vanilla jump. */
    private static final double NORMAL_JUMP = 1.2522;

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private final List<EffectUsedEvent> used = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = new DryPlayer(server);
        server.addPlayer(player);
        plugin = MockBukkit.load(RunePlugin.class);
        player.teleport(new Location(world, 0, 64, 0));
        player.setOnGround(true);
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(EffectUsedEvent event) {
                if (event.effectId().startsWith("charged_jump")) {
                    used.add(event);
                }
            }
        }, plugin);
    }

    /** MockBukkit does not say whether a player is on a ladder or in a liquid. */
    private static final class DryPlayer extends PlayerMock {

        DryPlayer(ServerMock server) {
            super(server, "Jumper");
        }

        @Override
        public boolean isClimbing() {
            return false;
        }

        @Override
        public boolean isInWater() {
            return false;
        }

        @Override
        public boolean isInLava() {
            return false;
        }
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune chargedJump() {
        return plugin.context().get(RuneRegistry.class).get("charged_jump");
    }

    private void wearLeggings(int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack leggings = items.create(items.get("gale_legendary_leggings"), 1);
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                plugin.context().get(ToolLoadout.class).install(leggings, chargedJump(), rank));
        player.getInventory().setLeggings(leggings);
    }

    private void charge(double seconds) {
        player.setSneaking(true);
        server.getScheduler().performTicks((long) (seconds * 20));
    }

    private void press(JumpPressEvent.Where where, double sneakSeconds) {
        server.getPluginManager().callEvent(new JumpPressEvent(player, where, sneakSeconds));
    }

    /** Space while still sneaking, then the tick that pushes. Returns the push. */
    private Vector jump() {
        player.setVelocity(new Vector());
        press(JumpPressEvent.Where.GROUND, 1);
        server.getScheduler().performTicks(1);
        return player.getVelocity();
    }

    @Test
    void itIsARareLeggingsRuneWithItsOwnButtonAndNoMaxRank() {
        assertEquals(Rarity.RARE, chargedJump().rarity());
        assertEquals(Set.of(Fit.LEGGINGS), chargedJump().fits());
        assertTrue(chargedJump().maxRank().isEmpty());
        assertTrue(chargedJump().hasOwnButton());
    }

    @Test
    void eachRankAddsHalfABlockPerHalfSecond() {
        var rules = new ChargedJumpRules(10);
        for (int rank = 1; rank <= 6; rank++) {
            double perStep = chargedJump().effect().valueAt(rank);
            assertEquals(0.5 * rank, perStep, 1e-9);
            assertEquals(0, rules.bonus(9, perStep), 1e-9);
            assertEquals(0.5 * rank, rules.bonus(10, perStep), 1e-9);
            assertEquals(2.0 * rank, rules.bonus(40, perStep), 1e-9);
        }
        assertEquals(40, rules.bonus(200, chargedJump().effect().valueAt(4)), 1e-9, "Rank 4 for 10 s");
    }

    @Test
    void thePushesReachTheHeightEvenAboveWhatOnePushCanDo() {
        assertEquals(NORMAL_JUMP, ChargedJumpRules.apex(ChargedJumpRules.JUMP_SPEED), 0.01);
        for (double height : new double[] {1.7, 5, 41, 62, 63, 150, 1000}) {
            var launch = ChargedJumpRules.launch(height);
            double reached = launch.fullPushes() * ChargedJumpRules.MAX_PUSH + ChargedJumpRules.apex(launch.lastPush());
            assertEquals(height, reached, 0.05, "height " + height);
            assertTrue(launch.lastPush() <= ChargedJumpRules.MAX_PUSH);
        }
        assertEquals(0, ChargedJumpRules.launch(41).fullPushes());
        assertTrue(ChargedJumpRules.launch(150).fullPushes() > 0);
    }

    @Test
    void chargingThenJumpingGoesHigher() {
        wearLeggings(2);
        charge(2);
        assertTrue(used.stream().allMatch(event -> event.effectId().equals("charged_jump_charge")));
        assertTrue(used.getLast().radius() > used.getFirst().radius(), "the ring grows");
        Vector push = jump();
        assertEquals(NORMAL_JUMP + 4, ChargedJumpRules.apex(push.getY()), 0.05);
        assertEquals("charged_jump", used.getLast().effectId());
        assertEquals(4, used.getLast().radius(), 1e-9);
    }

    @Test
    void aHugeChargePushesAgainOnTheWayUp() {
        wearLeggings(10);
        charge(30); // +300 blocks
        double reached = 0;
        double push = jump().getY();
        while (push == ChargedJumpRules.MAX_PUSH) {
            reached += push;
            player.setVelocity(new Vector());
            player.setLocation(player.getLocation().add(0, push, 0));
            player.setOnGround(false);
            server.getScheduler().performTicks(1);
            push = player.getVelocity().getY();
        }
        assertEquals(NORMAL_JUMP + 300, reached + ChargedJumpRules.apex(push), 0.1);
    }

    @Test
    void noFlyingKickWhileClimbing() {
        wearLeggings(4);
        assertTrue(kickedForFlying(), "no launch yet");
        charge(2);
        jump();
        assertFalse(kickedForFlying());
        server.getScheduler().performTicks(ChargedJumpListener.STALL_TICKS + 1);
        assertTrue(kickedForFlying(), "the climb is over");
    }

    private boolean kickedForFlying() {
        PlayerKickEvent kick = new PlayerKickEvent(
                player, Component.empty(), Component.empty(), PlayerKickEvent.Cause.FLYING_PLAYER);
        server.getPluginManager().callEvent(kick);
        return !kick.isCancelled();
    }

    @Test
    void releasingSneakCancelsTheCharge() {
        wearLeggings(2);
        charge(2);
        player.setSneaking(false);
        server.getPluginManager().callEvent(new PlayerToggleSneakEvent(player, false));
        charge(0.4); // a new charge, too short
        assertEquals(new Vector(), jump());

        charge(2);
        player.setVelocity(new Vector());
        press(JumpPressEvent.Where.GROUND, 0); // released in the same input as the jump
        server.getScheduler().performTicks(1);
        assertEquals(new Vector(), player.getVelocity());
    }

    @Test
    void nothingChargesInTheAir() {
        wearLeggings(2);
        player.setOnGround(false);
        charge(5);
        assertTrue(used.isEmpty());
        player.setOnGround(true);
        assertEquals(new Vector(), jump(), "landing starts a new charge");

        charge(2);
        player.setVelocity(new Vector());
        press(JumpPressEvent.Where.AIR, 2);
        server.getScheduler().performTicks(1);
        assertEquals(new Vector(), player.getVelocity());
    }

    @Test
    void aSneakJumpWithoutTheRuneIsUnchanged() {
        charge(5);
        assertEquals(new Vector(), jump());
        assertTrue(used.isEmpty());
    }
}

package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.foundations.input.DoubleTapEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.playerrunes.DashRune;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Echoes;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Input;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Dash Rune on foot (docs/jobs/agility.md), with the shipped numbers. */
class DashRuneTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private RuneRegistry runes;
    private PlayerLoadout loadout;
    private CooldownService cooldowns;
    private DashRune.Settings settings;
    private final List<EffectUsedEvent> used = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = server.addPlayer();
        runes = plugin.context().get(RuneRegistry.class);
        loadout = plugin.context().get(PlayerLoadout.class);
        cooldowns = plugin.context().get(CooldownService.class);
        settings = DashRune.Settings.from(plugin.context().config());
        // A high Account Level so Capacity does not get in the way.
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onUsed(EffectUsedEvent event) {
                used.add(event);
            }
        }, plugin);
        player.setOnGround(true);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void install(Rune rune, int rank) {
        assertEquals(Result.INSTALLED, loadout.install(player.getUniqueId(), rune, rank));
    }

    private void tap(Direction direction, boolean sneaking) {
        server.getPluginManager().callEvent(new DoubleTapEvent(player, direction, sneaking));
    }

    private double remaining() {
        return cooldowns.remaining(player.getUniqueId(), "dash");
    }

    /** The blocks a push covers on flat ground with no key held: vanilla's movement, tick by tick. */
    private static double travel(Vector push) {
        double x = Math.hypot(push.getX(), push.getZ());
        double y = push.getY();
        double height = 0;
        double travelled = 0;
        boolean onGround = true;
        for (int tick = 0; tick < 200; tick++) {
            double friction = onGround ? 0.6 * 0.91 : 0.91;
            travelled += x;
            height += y;
            onGround = height <= 0;
            height = Math.max(0, height);
            y = onGround ? -0.0784 : (y - 0.08) * 0.98;
            x *= friction;
        }
        return travelled;
    }

    @Test
    void itIsACommonPlayerRuneWithNoMaxRank() {
        Rune dash = runes.get("dash");
        assertEquals(Rarity.COMMON, dash.rarity());
        assertEquals(Set.of(Fit.PLAYER), dash.fits());
        assertTrue(dash.maxRank().isEmpty());
        assertTrue(dash.hasOwnButton());
    }

    /** The keys sent by the client: only the back key matters here. */
    private void backKey(boolean down) {
        Input input = new Input() {
            @Override
            public boolean isForward() {
                return false;
            }

            @Override
            public boolean isBackward() {
                return down;
            }

            @Override
            public boolean isLeft() {
                return false;
            }

            @Override
            public boolean isRight() {
                return false;
            }

            @Override
            public boolean isJump() {
                return false;
            }

            @Override
            public boolean isSneak() {
                return false;
            }

            @Override
            public boolean isSprint() {
                return false;
            }
        };
        server.getPluginManager().callEvent(new PlayerInputEvent(player, input));
    }

    @Test
    void pressingAKeyTwiceDashes() {
        install(runes.get("dash"), 1);
        backKey(true);
        backKey(false);
        assertTrue(used.isEmpty());
        backKey(true);
        assertEquals(1, used.size());
        assertTrue(player.getVelocity().getZ() < 0); // looking south: back is north
    }

    private long dashes() {
        return used.stream().filter(event -> event.effectId().equals("dash")).count();
    }

    private void tickEchoes(int ticks) {
        Echoes echoes = plugin.context().get(Echoes.class);
        for (int i = 0; i < ticks; i++) {
            echoes.tick(player);
        }
    }

    @Test
    void withEchoADashFiresTwiceWithOneCooldown() {
        install(runes.get("dash"), 1);
        install(runes.get("echo"), 1);
        tap(Direction.BACK, false);
        assertEquals(1, dashes());
        double cooldown = remaining();
        tickEchoes(9); // 0.5 s = 10 ticks
        assertEquals(1, dashes());
        tickEchoes(1);
        assertEquals(2, dashes());
        assertTrue(remaining() > 0 && remaining() <= cooldown);
        // An echo never echoes.
        tickEchoes(100);
        assertEquals(2, dashes());
    }

    @Test
    void withoutEchoADashFiresOnce() {
        install(runes.get("dash"), 1);
        tap(Direction.BACK, false);
        tickEchoes(100);
        assertEquals(1, dashes());
    }

    @Test
    void distanceAndCooldownPerRankNeverBelowFourSeconds() {
        double[] distances = {2, 4, 6, 8, 10, 12, 14};
        double[] seconds = {10, 8.5, 7, 5.5, 4, 4, 4};
        for (int rank = 1; rank <= distances.length; rank++) {
            double distance = runes.get("dash").effect().valueAt(rank);
            assertEquals(distances[rank - 1], distance, 1e-9, "rank " + rank);
            assertEquals(seconds[rank - 1], settings.cooldownAt(rank), 1e-9, "rank " + rank);
            assertEquals(seconds[rank - 1], settings.cooldownFor(distance), 1e-9, "rank " + rank);
            assertEquals(seconds[rank - 1], runes.get("dash").descriptionValues(rank).get("recharge"), 1e-9);
        }
    }

    @Test
    void aDashGoesTheTappedWayAboutItsDistance() {
        install(runes.get("dash"), 3);
        tap(Direction.LEFT, false); // the player looks south: left is east (+X)
        Vector push = player.getVelocity();
        assertTrue(push.getX() > 0);
        assertEquals(0, push.getZ(), 1e-9);
        assertEquals(6, travel(push), 0.15);
        assertEquals(7, remaining(), 0.1);
    }

    @Test
    void everyRankTravelsItsDistanceOnFlatGround() {
        for (int distance = 2; distance <= 20; distance++) {
            Vector push = new Vector(settings.speed(distance, true), settings.lift(), 0);
            assertEquals(distance, travel(push), distance * 0.02, "distance " + distance);
        }
    }

    @Test
    void theAirPushIsWeakerAndFallDamageStays() {
        install(runes.get("dash"), 3);
        player.setOnGround(false);
        player.setFallDistance(12);
        tap(Direction.FORWARD, false);
        assertEquals(6 / 6.0, player.getVelocity().getZ(), 1e-9);
        assertEquals(12, player.getFallDistance(), 1e-6);
    }

    @Test
    void thereIsNoSecondDashWhileRecharging() {
        install(runes.get("dash"), 1);
        tap(Direction.BACK, false);
        player.setVelocity(new Vector());
        tap(Direction.BACK, false);
        assertEquals(new Vector(), player.getVelocity());
        assertEquals(1, used.size());
    }

    @Test
    void theRechargeRuneNeverGoesBelowFourSeconds() {
        install(runes.get("dash"), 5);
        install(runes.get("recharge"), 5); // -40%
        tap(Direction.FORWARD, false);
        assertEquals(4, remaining(), 0.1);
    }

    @Test
    void theRechargeRuneShortensALongCooldown() {
        install(runes.get("dash"), 1);
        install(runes.get("recharge"), 5);
        tap(Direction.FORWARD, false);
        assertEquals(6, remaining(), 0.1);
    }

    @Test
    void twoSourcesMakeOneLongerDashWithTheShortestCooldown() {
        // A second source of the effect, like the built-in Dash of a later chestplate: 10 blocks (Rank 5).
        Rune other = runes.register(new Rune(
                new RuneItem("test_dash_source", Rarity.COMMON, Material.PAPER, "test_rune"),
                Effect.named("dash").with(10, 0, 1),
                Set.of(Fit.PLAYER)));
        install(runes.get("dash"), 3); // 6 blocks, 7 s
        install(other, 1);
        tap(Direction.FORWARD, false);
        assertEquals(1, used.size());
        assertEquals(16, used.get(0).radius(), 1e-9);
        assertEquals(16, travel(player.getVelocity()), 0.35);
        assertEquals(4, remaining(), 0.1);
    }

    @Test
    void noDashWithoutTheRuneWhileSneakingGlidingOrRiding() {
        tap(Direction.FORWARD, false);
        assertTrue(used.isEmpty());

        install(runes.get("dash"), 1);
        tap(Direction.FORWARD, true);
        player.setGliding(true);
        tap(Direction.FORWARD, false);
        player.setGliding(false);
        player.getWorld().spawn(player.getLocation(), org.bukkit.entity.Pig.class).addPassenger(player);
        tap(Direction.FORWARD, false);
        assertTrue(used.isEmpty());
        assertEquals(0, remaining(), 1e-9);
    }
}

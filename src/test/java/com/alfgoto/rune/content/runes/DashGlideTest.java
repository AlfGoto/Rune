package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.foundations.input.DoubleTapEvent;
import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.playerrunes.Launches;
import com.alfgoto.rune.gameplay.runes.CooldownService;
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
import org.bukkit.entity.Firework;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Dash Rune while gliding (docs/jobs/agility.md), with the shipped numbers. */
class DashGlideTest {

    /** A normal rocket, blocks per tick (config {@code agility.glide.rocket-speed}). */
    private static final double ROCKET = 1.7;

    /** MockBukkit has no firework boost: this player records the rocket asked for and spawns one. */
    private static final class Glider extends PlayerMock {
        final List<ItemStack> boosts = new ArrayList<>();
        Firework rocket;
        int ticks = 1000;

        Glider(ServerMock server) {
            super(server, "Glider");
        }

        @Override
        public Firework fireworkBoost(ItemStack firework) {
            boosts.add(firework);
            rocket = getWorld().spawn(getLocation(), Firework.class);
            return rocket;
        }

        @Override
        public int getTicksLived() {
            return ticks;
        }
    }

    private ServerMock server;
    private RunePlugin plugin;
    private Glider player;
    private RuneRegistry runes;
    private PlayerLoadout loadout;
    private CooldownService cooldowns;
    private final List<EffectUsedEvent> used = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        player = new Glider(server);
        server.addPlayer(player);
        runes = plugin.context().get(RuneRegistry.class);
        loadout = plugin.context().get(PlayerLoadout.class);
        cooldowns = plugin.context().get(CooldownService.class);
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onUsed(EffectUsedEvent event) {
                used.add(event);
            }
        }, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void install(Rune rune, int rank) {
        assertEquals(Result.INSTALLED, loadout.install(player.getUniqueId(), rune, rank));
    }

    private void openWings() {
        server.getPluginManager().callEvent(new EntityToggleGlideEvent(player, true));
        player.setGliding(true);
    }

    /** Wings open for a while already. */
    private void glide() {
        openWings();
        player.ticks += 40;
    }

    /** The keys the client sends: only Space matters here. */
    private void jumpKey(boolean down) {
        Input input = new Input() {
            @Override
            public boolean isForward() {
                return false;
            }

            @Override
            public boolean isBackward() {
                return false;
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
                return down;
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

    private void pressSpace() {
        jumpKey(false);
        jumpKey(true);
    }

    private double remaining() {
        return cooldowns.remaining(player.getUniqueId(), "dash");
    }

    @Test
    void spaceWhileGlidingFiresAPlainRocketAndNoItemIsUsed() {
        install(runes.get("dash"), 1);
        player.getInventory().setItemInMainHand(ItemStack.of(Material.FIREWORK_ROCKET, 5));
        glide();
        pressSpace();
        assertEquals(1, player.boosts.size());
        ItemStack rocket = player.boosts.get(0);
        assertEquals(Material.FIREWORK_ROCKET, rocket.getType());
        // No firework effect: the rocket cannot hurt.
        assertTrue(!(rocket.getItemMeta() instanceof FireworkMeta meta) || !meta.hasEffects());
        assertEquals(5, player.getInventory().getItemInMainHand().getAmount());
        assertEquals("dash_glide", used.get(0).effectId());
        assertEquals(10, remaining(), 0.1);
    }

    @Test
    void rankOneIsExactlyANormalRocket() {
        install(runes.get("dash"), 1);
        glide();
        pressSpace();
        player.setVelocity(new Vector());
        server.getScheduler().performTicks(2);
        assertEquals(new Vector(), player.getVelocity());
    }

    @Test
    void eachRankAddsTwentyPercent() {
        double[] percent = {100, 120, 140, 160, 180, 200, 220};
        for (int rank = 1; rank <= percent.length; rank++) {
            assertEquals(percent[rank - 1], runes.get("dash").descriptionValues(rank).get("boost"), 1e-9);
        }
        install(runes.get("dash"), 5);
        glide();
        pressSpace();
        assertEquals(4, remaining(), 0.1);
        server.getScheduler().performTicks(1);
        // Along the look (south), 180% of a rocket.
        assertEquals(1.8 * ROCKET, player.getVelocity().getZ(), 1e-6);
    }

    @Test
    void theBoostEndsWithItsRocket() {
        install(runes.get("dash"), 5);
        glide();
        pressSpace();
        player.rocket.remove();
        player.setVelocity(new Vector());
        server.getScheduler().performTicks(2);
        assertEquals(new Vector(), player.getVelocity());
    }

    @Test
    void theBoostEndsWithTheWings() {
        install(runes.get("dash"), 5);
        glide();
        pressSpace();
        player.setGliding(false);
        player.setVelocity(new Vector());
        server.getScheduler().performTicks(2);
        assertEquals(new Vector(), player.getVelocity());
    }

    @Test
    void boostSpeedsOfSeveralSourcesAddUp() {
        Rune other = runes.register(new Rune(
                new RuneItem("test_dash_source", Rarity.COMMON, Material.PAPER, "test_rune"),
                Effect.named("dash").with(10, 0, 1),
                Set.of(Fit.PLAYER)));
        install(runes.get("dash"), 3); // 140%
        install(other, 1); // 10 blocks, as Rank 5: 180%
        glide();
        pressSpace();
        assertEquals(4, remaining(), 0.1);
        server.getScheduler().performTicks(1);
        assertEquals(3.2 * ROCKET, player.getVelocity().getZ(), 1e-6);
    }

    @Test
    void thePressThatOpensTheWingsDoesNotBoost() {
        install(runes.get("dash"), 1);
        // The client's order: the wings open, then the key arrives, on the same tick or a little later.
        openWings();
        pressSpace();
        player.ticks += 3;
        pressSpace();
        assertTrue(player.boosts.isEmpty());
        assertEquals(0, remaining(), 1e-9);
        // A later press boosts.
        player.ticks += 1;
        pressSpace();
        assertEquals(1, player.boosts.size());
    }

    @Test
    void theKeyArrivingBeforeTheWingsDoesNotBoostEither() {
        install(runes.get("dash"), 1);
        player.setOnGround(false);
        pressSpace();
        openWings();
        jumpKey(true); // still held: not a new press
        assertTrue(player.boosts.isEmpty());
    }

    @Test
    void noBoostAndNoCooldownDuringALaunch() {
        install(runes.get("dash"), 1);
        glide();
        Launches launches = plugin.context().get(Launches.class);
        launches.start(player);
        pressSpace();
        assertTrue(player.boosts.isEmpty());
        assertEquals(0, remaining(), 1e-9);
        // At the top, it works again.
        launches.end(player);
        pressSpace();
        assertEquals(1, player.boosts.size());
    }

    @Test
    void theCooldownIsSharedWithTheDashOnFoot() {
        install(runes.get("dash"), 1);
        glide();
        pressSpace();
        pressSpace();
        assertEquals(1, player.boosts.size());
        player.setGliding(false);
        player.setOnGround(true);
        server.getPluginManager().callEvent(new DoubleTapEvent(player, Direction.FORWARD, false));
        assertEquals(1, used.size());
    }

    @Test
    void noBoostWithoutTheRuneOrWhileSneaking() {
        glide();
        pressSpace();
        install(runes.get("dash"), 1);
        server.getPluginManager()
                .callEvent(new JumpPressEvent(player, JumpPressEvent.Where.GLIDING, 1));
        assertTrue(player.boosts.isEmpty());
        assertEquals(0, remaining(), 1e-9);
    }
}

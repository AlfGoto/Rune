package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.foundations.input.JumpPressEvent.Where;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.playerrunes.Launches;
import com.alfgoto.rune.gameplay.runes.Activations;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Input;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerInputEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Take-off (docs/jobs/agility.md): one action per press, the height per Rank, once until landing, wings only. */
class TakeOffTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private RuneRegistry runes;
    private PlayerLoadout playerLoadout;
    private ToolLoadout toolLoadout;
    private Location ground;
    private final List<EffectUsedEvent> launches = new ArrayList<>();
    private final List<Where> presses = new ArrayList<>();

    private record Keys(boolean isJump) implements Input {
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
        public boolean isSneak() {
            return false;
        }

        @Override
        public boolean isSprint() {
            return false;
        }
    }

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        server.addWorld(new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }

            // Not in MockBukkit: the block under the middle of the box is enough here.
            @Override
            public boolean hasCollisionsIn(BoundingBox box) {
                return getBlockAt((int) Math.floor(box.getCenterX()), (int) Math.floor(box.getMinY()),
                        (int) Math.floor(box.getCenterZ())).getType().isSolid();
            }
        });
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        playerLoadout = plugin.context().get(PlayerLoadout.class);
        toolLoadout = plugin.context().get(ToolLoadout.class);
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onUsed(EffectUsedEvent event) {
                if (event.effectId().equals("take_off")) {
                    launches.add(event);
                }
            }

            @EventHandler
            public void onJump(JumpPressEvent event) {
                presses.add(event.where());
            }
        }, plugin);
        player.setOnGround(false);
        ground = player.getLocation().toBlockLocation().add(0.5, 0, 0.5);
        ground.getBlock().getRelative(0, -1, 0).setType(Material.STONE);
        player.teleport(ground);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune takeOff() {
        return runes.get("take_off");
    }

    /** A chestplate with Take-off, and the Elytra Rune if {@code wings}, worn. */
    private void wear(int takeOffRank, boolean wings) {
        ItemStack chestplate = items.create(items.get("gale_rare_chestplate"), 1);
        assertEquals(Result.INSTALLED, toolLoadout.install(chestplate, takeOff(), takeOffRank));
        if (wings) {
            assertEquals(Result.INSTALLED, toolLoadout.install(chestplate, runes.get("elytra"), 1));
        }
        player.getInventory().setChestplate(chestplate);
    }

    private void doubleJump() {
        assertEquals(Result.INSTALLED,
                playerLoadout.install(player.getUniqueId(), runes.get("double_jump"), 1));
    }

    private boolean openWings() {
        EntityToggleGlideEvent event = new EntityToggleGlideEvent(player, true);
        server.getPluginManager().callEvent(event);
        if (!event.isCancelled()) {
            player.setGliding(true);
        }
        return !event.isCancelled();
    }

    private void keys() {
        server.getPluginManager().callEvent(new PlayerInputEvent(player, new Keys(true)));
        server.getPluginManager().callEvent(new PlayerInputEvent(player, new Keys(false)));
    }

    /**
     * One press of Space in the air, as the client sends it: it opens its wings (if not open yet), then sends the
     * key. {@code keyFirst} = the other order. Returns how high the player was pushed (0 = not pushed).
     */
    private double press(boolean keyFirst) {
        player.setTicksLived(player.getTicksLived() + 5);
        player.setVelocity(new Vector(0, -0.5, 0));
        if (keyFirst) {
            keys();
        }
        if (!player.isGliding()) {
            openWings();
        }
        if (!keyFirst) {
            keys();
        }
        return Math.max(0, player.getVelocity().getY());
    }

    @Test
    void itIsACommonChestplateRuneWithNoMaxRank() {
        assertEquals(Rarity.COMMON, takeOff().item().rarity());
        assertEquals(Set.of(Fit.CHESTPLATE), takeOff().fits());
        assertTrue(takeOff().maxRank().isEmpty());
        assertTrue(takeOff().hasOwnButton());
        for (int rank = 1; rank <= 5; rank++) {
            assertEquals(5 + 5 * rank, takeOff().effect().valueAt(rank), 1e-9);
        }
    }

    @Test
    void withNoDoubleJumpTheFirstPressTakesOff() {
        wear(1, true);
        assertTrue(press(false) > 0);
        assertTrue(player.isGliding());
        assertEquals(1, launches.size());
        assertEquals(10, launches.get(0).radius(), 1e-9);
        // The climb is on: the Dash waits.
        assertTrue(plugin.context().get(Launches.class).climbing(player));
        // The press that opened the wings is not a press while gliding (no Dash).
        assertEquals(List.of(Where.AIR), presses);

        // The next one is, and does not take off again.
        assertEquals(0, press(false), 1e-9);
        assertEquals(List.of(Where.AIR, Where.GLIDING), presses);
        assertEquals(1, launches.size());
    }

    @Test
    void doubleJumpFirstThenTakeOffThenGliding() {
        for (boolean keyFirst : new boolean[] {false, true}) {
            launches.clear();
            presses.clear();
            player.setGliding(false);
            if (keyFirst) {
                // A new flight: log out and in forgets the last one.
                server.getPluginManager().callEvent(new org.bukkit.event.player.PlayerQuitEvent(
                        player, net.kyori.adventure.text.Component.empty(),
                        org.bukkit.event.player.PlayerQuitEvent.QuitReason.DISCONNECTED));
            } else {
                wear(1, true);
                doubleJump();
            }

            // A jump, and nothing else.
            assertTrue(press(keyFirst) > 0, "keyFirst " + keyFirst);
            assertFalse(player.isGliding(), "keyFirst " + keyFirst);
            assertTrue(launches.isEmpty());

            // The take-off, and nothing else.
            press(keyFirst);
            assertTrue(player.isGliding(), "keyFirst " + keyFirst);
            assertEquals(1, launches.size());

            // Then gliding.
            press(keyFirst);
            assertEquals(1, launches.size());
            assertEquals(List.of(Where.AIR, Where.AIR, Where.GLIDING), presses);
        }
    }

    @Test
    void nothingWithoutWings() {
        wear(1, false);
        openWings(); // the server never does this with no wings: even then, nothing
        assertTrue(launches.isEmpty());
    }

    @Test
    void onceUntilLanding() {
        wear(1, true);
        TakeOffListener listener = new TakeOffListener(p -> 10, 1.5, p -> true, new Launches(), new Activations(new CooldownService(p -> 0)));
        openWings();
        listener.onGlide(new EntityToggleGlideEvent(player, true));
        assertTrue(listener.tookOff(player));

        // The wings close in the air (water, lava...): still no second take-off.
        player.setGliding(false);
        for (int i = 0; i < 20; i++) {
            listener.tick(player);
        }
        player.setVelocity(new Vector());
        listener.onGlide(new EntityToggleGlideEvent(player, true));
        assertEquals(new Vector(), player.getVelocity());

        // "On ground" with nothing under the feet is not a landing.
        player.teleport(ground.clone().add(0, 20, 0));
        player.setOnGround(true);
        listener.tick(player);
        assertTrue(listener.tookOff(player));

        player.teleport(ground);
        listener.tick(player);
        assertFalse(listener.tookOff(player));
    }

    @Test
    void itClimbsToTheHeightThenStops() {
        wear(1, true);
        for (int height : new int[] {10, 15, 30}) {
            Launches climbs = new Launches();
            TakeOffListener listener = new TakeOffListener(p -> height, 1.5, p -> true, climbs, new Activations(new CooldownService(p -> 0)));
            player.teleport(ground);
            player.setGliding(true);
            listener.onGlide(new EntityToggleGlideEvent(player, true));
            assertTrue(climbs.climbing(player));

            double highest = 0;
            for (int tick = 0; tick < 100 && player.getVelocity().getY() > 0; tick++) {
                // The mock does not move players: apply the push, less a bit of gravity.
                player.teleport(player.getLocation().add(0, player.getVelocity().getY() - 0.05, 0));
                highest = player.getLocation().getY() - ground.getY();
                listener.tick(player);
            }
            assertEquals(new Vector(), player.getVelocity());
            assertEquals(height, highest, 0.6, "height " + height);
            assertFalse(climbs.climbing(player));
        }
    }

    @Test
    void aCeilingEndsTheClimb() {
        wear(1, true);
        Launches climbs = new Launches();
        TakeOffListener listener = new TakeOffListener(p -> 10, 1.5, p -> true, climbs, new Activations(new CooldownService(p -> 0)));
        player.setGliding(true);
        listener.onGlide(new EntityToggleGlideEvent(player, true));
        for (int tick = 0; tick <= TakeOffListener.STALL_TICKS; tick++) {
            listener.tick(player); // the player never moves
        }
        assertEquals(new Vector(), player.getVelocity());
        assertFalse(climbs.climbing(player));
    }
}

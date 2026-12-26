package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.blast.BlastCharges;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.text.Rarity;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.Material;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The Echoes service and its call from the right-click Active Runes (docs/services/echoes.md). */
class EchoesTest {

    private static final int DELAY = 10;

    private ServerMock server;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private ActiveRunes active;
    private Activations activations;
    private CooldownService cooldowns;
    private Echoes echoes;
    private PlayerMock player;
    private final AtomicBoolean hasEcho = new AtomicBoolean(true);
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final AtomicInteger ran = new AtomicInteger();
    private final AtomicInteger cooldownsStarted = new AtomicInteger();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // Not the real plugin: its join listeners use what MockBukkit does not have, which skips the test.
        Plugin plugin = MockBukkit.createMockPlugin("echo_test");
        items = new ItemRegistry(plugin, ToolConfig.defaults());
        runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        loadout = new ToolLoadout(plugin, items, runes);
        // The reduction is read once for each cooldown that starts: counting it counts the cooldowns.
        cooldowns = new CooldownService(p -> {
            cooldownsStarted.incrementAndGet();
            return 0;
        });
        active = new ActiveRunes(loadout, stack -> false);
        activations = new Activations(cooldowns);
        activations.addClickSource(active);
        echoes = new Echoes(p -> hasEcho.get(), DELAY);
        activations.echoWith(echoes);
        server.getPluginManager().registerEvents(echoes, plugin);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune activeRune(String id, Effect<RuneClickEvent> effect) {
        return runes.register(Rune.active(
                new RuneItem(id, Rarity.COMMON, Material.PAPER, "test_rune"),
                effect.with(1, 1),
                Set.of(Fit.PICKAXE),
                null,
                RankValues.of(10, 0)));
    }

    private Rune countingRune(String id) {
        return activeRune(id, Effect.builder(id, EffectTriggers.CLICK).does(context -> ran.incrementAndGet()));
    }

    /** Puts a pickaxe with {@code rune} in the main hand and right-clicks with it. */
    private void clickWith(Rune rune) {
        ItemStack tool = items.create(
                items.register(RuneItem.tool("echo_pick", Rarity.EPIC, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        loadout.install(tool, rune, 1);
        player.getInventory().setItemInMainHand(tool);
        activations.onClick(new RuneClickEvent(player, ClickType.RIGHT, tool));
    }

    private void tick(int times) {
        for (int i = 0; i < times; i++) {
            echoes.tick(player);
        }
    }

    @Test
    void oneClickRunsTheEffectTwiceWithOneCooldown() {
        Rune rune = countingRune("twice");
        clickWith(rune);
        tick(DELAY - 1);
        assertEquals(1, ran.get());
        tick(1);
        assertEquals(2, ran.get());
        assertEquals(1, cooldownsStarted.get());
        assertTrue(cooldowns.remaining(player.getUniqueId(), rune.id()) > 0);
    }

    @Test
    void anEchoNeverEchoes() {
        clickWith(countingRune("once_more"));
        tick(DELAY * 10);
        assertEquals(2, ran.get());
    }

    @Test
    void withoutTheEchoRuneThereIsOneUse() {
        hasEcho.set(false);
        clickWith(countingRune("alone"));
        tick(DELAY * 3);
        assertEquals(1, ran.get());
    }

    /** A Rune like Turret: a click starts it, a click while it runs turns it off. */
    private Rune toggleRune(String id, Set<java.util.UUID> running) {
        return activeRune(id, Effect.builder(id, EffectTriggers.CLICK).does(context -> {
                    ran.incrementAndGet();
                    java.util.UUID who = context.player().getUniqueId();
                    if (!running.remove(who)) {
                        running.add(who);
                    }
                }))
                .runningWhile(running::contains);
    }

    @Test
    void aToggleRuneEchoesAfterItsEndAndAClickThatEndsItDoesNot() {
        Set<java.util.UUID> running = new java.util.HashSet<>();
        Rune rune = toggleRune("toggle", running);
        clickWith(rune);
        // Running: the delay does not count down.
        tick(DELAY * 3);
        assertEquals(1, ran.get());
        // The run ends by itself: the echo comes one delay later and starts a second run.
        running.clear();
        tick(DELAY);
        assertEquals(2, ran.get());
        assertTrue(running.contains(player.getUniqueId()));
    }

    @Test
    void endingARuneYourselfLosesTheEcho() {
        Set<java.util.UUID> running = new java.util.HashSet<>();
        running.add(player.getUniqueId());
        clickWith(toggleRune("stopped", running));
        // The click turned it off: no echo is waiting.
        tick(DELAY * 3);
        assertEquals(1, ran.get());
        assertFalse(running.contains(player.getUniqueId()));
    }

    @Test
    void aTimedRuneGetsASecondFullWindow() {
        BlastCharges charges = new BlastCharges(now::get);
        Rune rune = activeRune(
                        "timed",
                        Effect.builder("timed", EffectTriggers.CLICK).does(context -> {
                            ran.incrementAndGet();
                            charges.arm(player.getUniqueId(), "timed", 3);
                        }))
                .runningWhile(id -> charges.isArmed(id, "timed"));
        clickWith(rune);

        // The window is open: the delay does not count down.
        tick(DELAY * 3);
        assertEquals(1, ran.get());

        now.addAndGet(3_000);
        tick(DELAY - 1);
        assertEquals(1, ran.get());
        tick(1);
        assertEquals(2, ran.get());
        // The echo armed a full second window.
        assertTrue(charges.isArmed(player.getUniqueId(), "timed"));
    }

    @Test
    void anEchoIsLostWhenTheToolNoLongerHasTheRune() {
        clickWith(countingRune("dropped"));
        player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        tick(DELAY * 2);
        assertEquals(1, ran.get());
    }

    @Test
    void deathCancels() {
        AtomicInteger again = new AtomicInteger();
        echoes.fired(player, () -> again.incrementAndGet() > 0);
        player.setHealth(0);
        tick(DELAY * 2);
        assertEquals(0, again.get());
    }

    @Test
    void quitCancels() {
        AtomicInteger again = new AtomicInteger();
        echoes.fired(player, () -> again.incrementAndGet() > 0);
        player.disconnect();
        tick(DELAY * 2);
        assertEquals(0, again.get());
    }

    @Test
    void worldChangeCancels() {
        AtomicInteger again = new AtomicInteger();
        echoes.fired(player, () -> again.incrementAndGet() > 0);
        server.getPluginManager().callEvent(new PlayerChangedWorldEvent(player, player.getWorld()));
        tick(DELAY * 2);
        assertEquals(0, again.get());
    }
}

package com.alfgoto.rune.gameplay.playerrunes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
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
import com.alfgoto.rune.gameplay.runes.ActiveRuneListener;
import com.alfgoto.rune.gameplay.runes.ActiveRunes;
import com.alfgoto.rune.gameplay.runes.CapacityCost;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class EchoRuneTest {

    private static final int DELAY = 20;

    private ServerMock server;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private ActiveRunes active;
    private EchoRune echo;
    private PlayerMock player;
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final AtomicInteger ran = new AtomicInteger();
    private final AtomicInteger cooldownsStarted = new AtomicInteger();
    private final List<String> used = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // Not the real plugin: its join listeners use what MockBukkit does not have, which skips the test.
        Plugin plugin = MockBukkit.createMockPlugin("echo_test");
        items = new ItemRegistry(plugin, ToolConfig.defaults());
        runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        loadout = new ToolLoadout(plugin, items, runes);
        // The reduction is read once for each cooldown that starts: counting it counts the cooldowns.
        active = new ActiveRunes(loadout, stack -> false, new CooldownService(p -> {
            cooldownsStarted.incrementAndGet();
            return 0;
        }));
        active.addListener(new ActiveRuneListener() {
            @Override
            public void onUsed(Player who, Rune rune, double seconds) {
                used.add(rune.id());
            }
        });
        echo = new EchoRune(active, items, p -> true, DELAY);
        active.addListener(echo);
        server.getPluginManager().registerEvents(echo, plugin);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /**
     * The real plugin on a new server, for its registry. It loads before any world exists, then its listeners are
     * dropped so a player can join: MockBukkit has no populators and no virtual host.
     */
    private RunePlugin shipped() {
        MockBukkit.unmock();
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        HandlerList.unregisterAll(plugin);
        player = server.addPlayer();
        return plugin;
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
        return activeRune(
                id,
                Effect.builder(id, EffectTriggers.CLICK).does(context -> ran.incrementAndGet()));
    }

    /** Puts a pickaxe with {@code rune} in the main hand and right-clicks with it. */
    private ItemStack clickWith(Rune rune) {
        ItemStack tool = items.create(
                items.register(RuneItem.tool("echo_pick", Rarity.EPIC, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        loadout.install(tool, rune, 1);
        player.getInventory().setItemInMainHand(tool);
        active.onClick(new RuneClickEvent(player, ClickType.RIGHT, tool));
        return tool;
    }

    private void tick(int times) {
        for (int i = 0; i < times; i++) {
            echo.tick(player);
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
        assertEquals(List.of("twice"), used);
        assertEquals(1, cooldownsStarted.get());
        assertTrue(active.secondsLeft(player.getUniqueId(), rune) > 0);
    }

    @Test
    void anEchoNeverEchoes() {
        clickWith(countingRune("once_more"));
        tick(DELAY * 10);
        assertEquals(2, ran.get());
    }

    @Test
    void aRuneThatSaysNoEchoRunsOnce() {
        clickWith(countingRune("switch_off").noEcho());
        tick(DELAY * 3);
        assertEquals(1, ran.get());
    }

    @Test
    void turretWormFormAndFlyingSwordNeverEcho() {
        RuneRegistry registry = shipped().context().get(RuneRegistry.class);
        for (String id : List.of("turret", "worm_form", "flying_sword")) {
            assertFalse(registry.get(id).echoes(), id);
        }
    }

    @Test
    void blastRunesSayTheyRunWhileArmed() {
        RunePlugin plugin = shipped();
        RuneRegistry registry = plugin.context().get(RuneRegistry.class);
        ActiveRunes real = plugin.context().get(ActiveRunes.class);
        for (String id : List.of("blast_mine", "great_blast")) {
            Rune rune = registry.get(id);
            assertFalse(rune.isRunning(player.getUniqueId()), id);
            assertTrue(real.fireFree(
                    new RuneClickEvent(player, ClickType.RIGHT, new ItemStack(Material.IRON_PICKAXE)), rune, 1), id);
            assertTrue(rune.isRunning(player.getUniqueId()), id);
        }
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

        now.addAndGet(2_999);
        assertTrue(charges.isArmed(player.getUniqueId(), "timed"));
        now.addAndGet(1);
        assertFalse(charges.isArmed(player.getUniqueId(), "timed"));
    }

    @Test
    void switchingSlotCancelsEvenWhenThePlayerComesBack() {
        clickWith(countingRune("switched"));
        server.getPluginManager().callEvent(new PlayerItemHeldEvent(player, 0, 1));
        tick(DELAY * 2);
        assertEquals(1, ran.get());
    }

    @Test
    void noLongerHoldingTheToolCancels() {
        ItemStack tool = clickWith(countingRune("dropped"));
        player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        tick(1);
        player.getInventory().setItemInMainHand(tool);
        tick(DELAY * 2);
        assertEquals(1, ran.get());
    }

    @Test
    void deathCancels() {
        clickWith(countingRune("died"));
        ItemStack tool = player.getInventory().getItemInMainHand().clone();
        player.setHealth(0);
        // Hand the tool back: only the death event may cancel the echo here.
        player.getInventory().setItemInMainHand(tool);
        tick(DELAY * 2);
        assertEquals(1, ran.get());
    }

    @Test
    void quitCancels() {
        clickWith(countingRune("left"));
        player.disconnect();
        tick(DELAY * 2);
        assertEquals(1, ran.get());
    }

    @Test
    void worldChangeCancels() {
        clickWith(countingRune("travelled"));
        server.getPluginManager().callEvent(new PlayerChangedWorldEvent(player, player.getWorld()));
        tick(DELAY * 2);
        assertEquals(1, ran.get());
    }
}

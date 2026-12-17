package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class CooldownServiceTest {

    private ServerMock server;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private Rune recharge;
    private final AtomicLong now = new AtomicLong(1_000_000);
    private ItemStack held;
    private CooldownService service;
    private Player player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = new ItemRegistry(plugin, ToolConfig.defaults());
        RuneRegistry runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        loadout = new ToolLoadout(plugin, items, runes);
        Effect<?> effect = Effect.named(Cooldowns.EFFECT_ID);
        recharge = runes.register(new Rune(
                new RuneItem("recharge", Rarity.COMMON, Material.PAPER, "test_rune"),
                effect.with(8, 8, 5),
                Set.of(Fit.SHOVEL)));
        held = items.create(
                items.register(RuneItem.tool("test_shovel", Rarity.EPIC, ToolKind.SHOVEL, "test_rune", ToolSpec.DEFAULT)),
                1);
        service = new CooldownService(p -> loadout.total(held, Cooldowns.EFFECT_ID), now::get);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void startsAndCountsDown() {
        assertEquals(10, service.start(player, "trait:test", 10), 1e-9);
        assertEquals(10, service.remaining(player.getUniqueId(), "trait:test"), 1e-9);
        now.addAndGet(4000);
        assertEquals(6, service.remaining(player.getUniqueId(), "trait:test"), 1e-9);
        now.addAndGet(6000);
        assertEquals(0, service.remaining(player.getUniqueId(), "trait:test"), 1e-9);
    }

    @Test
    void rechargeShortensAClickTraitCooldown() {
        // Sandworm / Rift use the same call as every other click Trait: start(player, key, seconds).
        loadout.install(held, recharge, 5); // 40 %
        assertEquals(12, service.start(player, "trait:sandworm", 20), 1e-9);
        assertEquals(12, service.remaining(player.getUniqueId(), "trait:sandworm"), 1e-9);
    }

    @Test
    void startAfterCountsTheCooldownFromTheEndOfTheEffect() {
        // A 10 s effect, then a 30 s cooldown: ready 40 s after the click, 30 s after the effect ends.
        assertEquals(30, service.startAfter(player, "worm_form", 10, 30), 1e-9);
        assertEquals(40, service.remaining(player.getUniqueId(), "worm_form"), 1e-9);
        now.addAndGet(10_000);
        assertEquals(30, service.remaining(player.getUniqueId(), "worm_form"), 1e-9);
        now.addAndGet(30_000);
        assertEquals(0, service.remaining(player.getUniqueId(), "worm_form"), 1e-9);
    }

    @Test
    void startAfterReducesOnlyTheCooldownPart() {
        loadout.install(held, recharge, 5); // 40 %
        assertEquals(18, service.startAfter(player, "worm_form", 10, 30), 1e-9);
        assertEquals(28, service.remaining(player.getUniqueId(), "worm_form"), 1e-9);
    }

    @Test
    void startAfterIsReplacedWhenTheEffectEndsEarly() {
        service.startAfter(player, "worm_form", 10, 30);
        now.addAndGet(3_000); // the effect ends after 3 s (death, quit)
        service.start(player, "worm_form", 30);
        assertEquals(30, service.remaining(player.getUniqueId(), "worm_form"), 1e-9);
    }

    @Test
    void keysAndPlayersAreIndependent() {
        service.start(player, "a", 10);
        assertEquals(0, service.remaining(player.getUniqueId(), "b"), 1e-9);
        assertEquals(0, service.remaining(server.addPlayer().getUniqueId(), "a"), 1e-9);
    }

    @Test
    void sweepFiresOneReadyEventWhenACooldownEnds() {
        List<CooldownReadyEvent> heard = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(CooldownReadyEvent event) {
                heard.add(event);
            }
        }, MockBukkit.createMockPlugin());

        service.start(player, "great_dig", 15);
        service.sweep(player);
        assertEquals(0, heard.size());
        now.addAndGet(15_000);
        service.sweep(player);
        service.sweep(player);
        assertEquals(1, heard.size());
        assertEquals("great_dig", heard.get(0).key());
        assertEquals(15, heard.get(0).cooldownSeconds(), 1e-9);
    }

    @Test
    void sweepGivesNoEventWhenTheCooldownWasRestarted() {
        List<CooldownReadyEvent> heard = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(CooldownReadyEvent event) {
                heard.add(event);
            }
        }, MockBukkit.createMockPlugin());

        service.start(player, "great_dig", 10);
        now.addAndGet(5_000);
        service.start(player, "great_dig", 10); // restarted before the end
        now.addAndGet(6_000);
        service.sweep(player);
        assertEquals(0, heard.size());
    }

    @Test
    void blockedFiresAnEventWhileRecharging() {
        List<CooldownBlockedEvent> heard = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(CooldownBlockedEvent event) {
                heard.add(event);
            }
        }, MockBukkit.createMockPlugin());

        assertFalse(service.blocked(player, "trait:test", held));
        service.start(player, "trait:test", 10);
        assertTrue(service.blocked(player, "trait:test", held));
        assertEquals(1, heard.size());
        assertEquals(10, heard.get(0).secondsLeft(), 1e-9);
        assertEquals("trait:test", heard.get(0).key());
    }
}

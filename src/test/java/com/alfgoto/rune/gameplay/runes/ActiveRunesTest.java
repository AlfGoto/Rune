package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectAction;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class ActiveRunesTest {

    private ServerMock server;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private ActiveRunes active;
    private Activations activations;
    private CooldownService cooldowns;
    private final AtomicLong now = new AtomicLong(1_000_000);
    private boolean broken;
    private final AtomicInteger ran = new AtomicInteger();
    private final List<String> heard = new ArrayList<>();

    private Rune activeRune(String id, boolean passes) {
        Effect<RuneClickEvent> effect = Effect.builder(id, EffectTriggers.CLICK)
                .when(context -> passes)
                .does(context -> ran.incrementAndGet());
        return runes.register(Rune.active(
                new RuneItem(id, Rarity.COMMON, Material.PAPER, "test_rune"),
                effect.with(1, 1),
                Set.of(Fit.PICKAXE),
                null,
                RankValues.of(10, -2, 3)));
    }

    private Rune passiveRune(String id) {
        Effect<?> effect = Effect.named(id);
        return runes.register(new Rune(
                new RuneItem(id, Rarity.COMMON, Material.PAPER, "test_rune"), effect.with(1, 1), Set.of(Fit.PICKAXE)));
    }

    private ItemStack pick() {
        return items.create(
                items.register(RuneItem.tool("epic_pick", Rarity.EPIC, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
    }

    private void click(Player player, ClickType click, ItemStack tool) {
        activations.onClick(new RuneClickEvent(player, click, tool));
    }

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = new ItemRegistry(plugin, ToolConfig.defaults());
        runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        loadout = new ToolLoadout(plugin, items, runes);
        cooldowns = new CooldownService(player -> 0, now::get);
        active = new ActiveRunes(loadout, stack -> broken);
        activations = new Activations(cooldowns);
        activations.addClickSource(active);
        activations.addListener((player, outcomes) -> {
            for (ActivationListener.Outcome outcome : outcomes) {
                String key = ((net.kyori.adventure.text.TranslatableComponent) outcome.name()).key();
                heard.add((outcome.recharging() ? "cooldown " : "used ")
                        + key.substring(key.lastIndexOf('.') + 1) + " " + outcome.seconds());
            }
        });
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void everyActiveRuneFiresOnOneRightClickInAnySlot() {
        Player player = server.addPlayer();
        ItemStack tool = pick();
        loadout.install(tool, passiveRune("passive_first"), 1);
        loadout.install(tool, activeRune("slot_two", true), 1);
        loadout.install(tool, activeRune("slot_three", true), 1);

        click(player, ClickType.RIGHT, tool);
        assertEquals(List.of("used slot_two 10.0", "used slot_three 10.0"), heard);
        assertEquals(2, ran.get());
        assertTrue(active.hasActiveRune(tool));
    }

    @Test
    void aRuneOnCooldownDoesNotBlockTheOthers() {
        Player player = server.addPlayer();
        Rune first = activeRune("first_rune", true);
        Rune second = activeRune("second_rune", true);
        ItemStack firstOnly = pick();
        ItemStack both = pick();
        loadout.install(firstOnly, first, 1);
        loadout.install(both, first, 1);
        loadout.install(both, second, 1);

        click(player, ClickType.RIGHT, firstOnly); // first_rune is now recharging
        heard.clear();
        click(player, ClickType.RIGHT, both);
        assertEquals(List.of("cooldown first_rune 10.0", "used second_rune 10.0"), heard);
        assertEquals(2, ran.get());
    }

    @Test
    void cooldownBlocksReuseUntilItEnds() {
        Player player = server.addPlayer();
        ItemStack tool = pick();
        Rune rune = activeRune("cool_rune", true);
        loadout.install(tool, rune, 2); // cooldown 8 s at Rank 2

        click(player, ClickType.RIGHT, tool);
        assertEquals(8.0, cooldowns.remaining(player.getUniqueId(), rune.id()));
        now.addAndGet(3_000);
        click(player, ClickType.RIGHT, tool);
        assertEquals(1, ran.get());
        assertEquals("cooldown cool_rune 5.0", heard.get(1));

        now.addAndGet(5_000);
        assertEquals(0, cooldowns.remaining(player.getUniqueId(), rune.id()));
        click(player, ClickType.RIGHT, tool);
        assertEquals(2, ran.get());
    }

    @Test
    void cooldownIsPerPlayerAndFollowsTheRuneToAnotherTool() {
        Player one = server.addPlayer();
        Player two = server.addPlayer();
        Rune rune = activeRune("shared_rune", true);
        ItemStack toolA = pick();
        ItemStack toolB = pick();
        loadout.install(toolA, rune, 1);
        loadout.install(toolB, rune, 1);

        click(one, ClickType.RIGHT, toolA);
        click(one, ClickType.RIGHT, toolB);
        assertEquals(1, ran.get());
        click(two, ClickType.RIGHT, toolA);
        assertEquals(2, ran.get());
    }

    @Test
    void aToolWithOnlyPassiveRunesFiresNothing() {
        Player player = server.addPlayer();
        ItemStack tool = pick();
        loadout.install(tool, passiveRune("passive"), 1);

        click(player, ClickType.RIGHT, tool);
        assertEquals(0, ran.get());
        assertTrue(active.activeRunes(tool).isEmpty());
        assertTrue(!active.hasActiveRune(tool));
    }

    @Test
    void aFailedConditionDoesNotStartTheCooldown() {
        Player player = server.addPlayer();
        ItemStack tool = pick();
        Rune rune = activeRune("never", false);
        loadout.install(tool, rune, 1);

        click(player, ClickType.RIGHT, tool);
        assertEquals(0, ran.get());
        assertEquals(0, cooldowns.remaining(player.getUniqueId(), rune.id()));
        assertTrue(heard.isEmpty());
    }

    @Test
    void aBrokenToolDoesNotTriggerItsActiveRune() {
        Player player = server.addPlayer();
        ItemStack tool = pick();
        loadout.install(tool, activeRune("broken_rune", true), 1);

        broken = true;
        click(player, ClickType.RIGHT, tool);
        assertEquals(0, ran.get());
        assertTrue(heard.isEmpty());
        broken = false;
        click(player, ClickType.RIGHT, tool);
        assertEquals(1, ran.get());
    }

    @Test
    void anythingThatIsNotARuneToolIsIgnored() {
        Player player = server.addPlayer();
        click(player, ClickType.RIGHT, new ItemStack(Material.STICK));
        click(player, ClickType.LEFT, new ItemStack(Material.AIR));
        assertTrue(heard.isEmpty());
    }

    @Test
    void aRuneWithAClickEffectMustBeActive() {
        Effect<?> clickEffect = Effect.builder("bad", EffectTriggers.CLICK).does(EffectAction.nothing());
        RuneItem item = new RuneItem("bad", Rarity.COMMON, Material.PAPER, "test_rune");
        assertThrows(
                IllegalArgumentException.class, () -> new Rune(item, clickEffect.with(1, 1), Set.of(Fit.PICKAXE)));
    }
}

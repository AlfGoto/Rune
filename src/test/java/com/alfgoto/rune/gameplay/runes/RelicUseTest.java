package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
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
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import net.kyori.adventure.text.TranslatableComponent;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** A Relic is a source of {@link Activations}: a click with a Relic and an Active Rune is one input. */
class RelicUseTest {

    private ServerMock server;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private Activations activations;
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final AtomicInteger runeRan = new AtomicInteger();
    private final AtomicInteger relicRan = new AtomicInteger();
    private final AtomicBoolean relicHasWork = new AtomicBoolean(true);
    private final List<List<String>> inputs = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = new ItemRegistry(plugin, ToolConfig.defaults());
        runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        loadout = new ToolLoadout(plugin, items, runes);
        activations = new Activations(new CooldownService(player -> 0, now::get));
        activations.addClickSource(new ActiveRunes(loadout, stack -> false));
        // The Relic source: what a Relic class gives for a right-click.
        activations.addClickSource(event -> {
            if (items.of(event.item()).filter(item -> item.id().equals("test_relic")).isEmpty()) {
                return List.of();
            }
            return List.of(RelicUse.of(items, event.item(), "trait:test_relic", 20, () -> {
                relicRan.incrementAndGet();
                return relicHasWork.get();
            }, () -> true));
        });
        activations.addListener((player, outcomes) -> {
            List<String> line = new ArrayList<>();
            for (ActivationListener.Outcome outcome : outcomes) {
                String key = ((TranslatableComponent) outcome.name()).key();
                line.add((outcome.recharging() ? "cooldown " : "used ")
                        + key.substring(key.lastIndexOf('.') + 1) + " " + outcome.seconds());
            }
            inputs.add(line);
        });
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack relicWithRune() {
        Effect<RuneClickEvent> effect = Effect.builder("test_active", EffectTriggers.CLICK)
                .when(context -> true)
                .does(context -> runeRan.incrementAndGet());
        Rune rune = runes.register(Rune.active(
                new RuneItem("test_active", Rarity.COMMON, Material.PAPER, "test_rune"),
                effect.with(1, 1),
                Set.of(Fit.PICKAXE),
                null,
                RankValues.of(10, -2, 3)));
        ItemStack tool = items.create(
                items.register(RuneItem.tool("test_relic", Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        loadout.install(tool, rune, 1);
        return tool;
    }

    private void click(Player player, ItemStack tool) {
        activations.onClick(new RuneClickEvent(player, ClickType.RIGHT, tool));
    }

    @Test
    void aRelicAndARuneOnOneClickAreOneInputWithTheirOwnCooldown() {
        Player player = server.addPlayer();
        ItemStack tool = relicWithRune();

        click(player, tool);
        assertEquals(1, inputs.size(), "one input = one action bar message");
        assertEquals(List.of("used test_active 10.0", "used test_relic 20.0"),
                inputs.get(0).stream().sorted().toList());
        assertEquals(1, runeRan.get());
        assertEquals(1, relicRan.get());

        // The Relic recharges for 20 s, the Rune for 10 s: after 11 s only the Rune is ready.
        now.addAndGet(11_000);
        inputs.clear();
        click(player, tool);
        assertEquals(1, inputs.size());
        assertTrue(inputs.get(0).stream().anyMatch(line -> line.startsWith("cooldown test_relic")));
        assertTrue(inputs.get(0).stream().anyMatch(line -> line.startsWith("used test_active")));
        assertEquals(2, runeRan.get());
        assertEquals(1, relicRan.get());
    }

    @Test
    void aRelicWithNothingToDoStartsNoCooldown() {
        Player player = server.addPlayer();
        ItemStack tool = relicWithRune();
        relicHasWork.set(false);

        click(player, tool);
        assertEquals(1, relicRan.get());
        relicHasWork.set(true);
        inputs.clear();
        click(player, tool);
        // The Relic never started a cooldown, so it fires again at once.
        assertEquals(2, relicRan.get());
        assertTrue(inputs.get(0).stream().anyMatch(line -> line.startsWith("used test_relic")));
    }
}

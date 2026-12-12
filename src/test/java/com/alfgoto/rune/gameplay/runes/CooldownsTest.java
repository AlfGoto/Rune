package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class CooldownsTest {

    private ServerMock server;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private Rune recharge;
    private final List<Double> heard = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = new ItemRegistry(plugin, ToolConfig.defaults());
        runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        loadout = new ToolLoadout(plugin, items, runes);
        Effect<?> effect = Effect.named(Cooldowns.EFFECT_ID);
        recharge = runes.register(new Rune(
                new RuneItem("recharge", Rarity.COMMON, Material.PAPER, "test_rune"),
                effect.with(8, 8, 5),
                Set.of(Fit.PICKAXE, Fit.AXE)));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack tool(String id, ToolKind kind) {
        return items.create(items.register(RuneItem.tool(id, Rarity.EPIC, kind, "test_rune", ToolSpec.DEFAULT)), 1);
    }

    /** {@code seconds} shortened by the reduction installed on {@code tool}. */
    private double reduced(double seconds, ItemStack tool) {
        return Cooldowns.reduce(seconds, loadout.total(tool, Cooldowns.EFFECT_ID));
    }

    @Test
    void cooldownShrinksWithRanks() {
        ItemStack pick = tool("epic_pick", ToolKind.PICKAXE);
        assertEquals(10, reduced(10, pick), 1e-9);
        loadout.install(pick, recharge, 1);
        assertEquals(9.2, reduced(10, pick), 1e-9);

        ItemStack other = tool("epic_pick_2", ToolKind.PICKAXE);
        loadout.install(other, recharge, 5);
        assertEquals(6, reduced(10, other), 1e-9);
    }

    @Test
    void reductionIsClampedTo60Percent() {
        assertEquals(4, Cooldowns.reduce(10, 100), 1e-9);
        assertEquals(4, Cooldowns.reduce(10, 60), 1e-9);
        // A negative total never makes a cooldown longer.
        assertEquals(10, Cooldowns.reduce(10, -20), 1e-9);
    }

    @Test
    void aRuneOnAnotherToolDoesNotCount() {
        ItemStack pick = tool("epic_pick", ToolKind.PICKAXE);
        ItemStack axe = tool("epic_axe", ToolKind.AXE);
        loadout.install(pick, recharge, 5);
        assertEquals(10, reduced(10, axe), 1e-9);
    }

    @Test
    void aTraitCooldownReductionShortensTheClickTraitCooldown() {
        // Every click Trait starts its cooldown through CooldownService, which reads this reduction.
        ItemStack pick = items.create(
                items.register(RuneItem.tool(
                        "trait_pick",
                        Rarity.EPIC,
                        ToolKind.PICKAXE,
                        "test_rune",
                        ToolSpec.DEFAULT.withTrait("quick", 0, TraitBinding.always(Cooldowns.EFFECT_ID, 25)))),
                1);
        assertEquals(7.5, reduced(10, pick), 1e-9);
        loadout.install(pick, recharge, 5); // 25 + 40 = 65, clamped to 60
        assertEquals(4, reduced(10, pick), 1e-9);
    }

    @Test
    void activeRuneCooldownIsShortenedWhenItStarts() {
        Effect<RuneClickEvent> click = Effect.builder("test_click", EffectTriggers.CLICK).does(EffectAction.nothing());
        Rune active = runes.register(Rune.active(
                new RuneItem("test_click", Rarity.COMMON, Material.PAPER, "test_rune"),
                click.with(1, 1),
                Set.of(Fit.PICKAXE),
                null,
                RankValues.of(10, 0)));
        Player player = server.addPlayer();
        ItemStack pick = tool("epic_pick", ToolKind.PICKAXE);
        ActiveRunes runner = new ActiveRunes(
                loadout,
                stack -> false,
                new CooldownService(p -> loadout.total(pick, Cooldowns.EFFECT_ID), () -> 1_000_000L));
        runner.addListener(new ActiveRuneListener() {
            @Override
            public void onUsed(Player player, Rune rune, double seconds) {
                heard.add(seconds);
            }

            @Override
            public void onCooldown(Player player, Rune rune, double secondsLeft) {}
        });
        loadout.install(pick, active, 1);
        loadout.install(pick, recharge, 2);

        runner.onClick(new RuneClickEvent(player, ClickType.RIGHT, pick));
        assertEquals(1, heard.size());
        assertEquals(8.4, heard.get(0), 1e-9);
        assertEquals(8.4, runner.secondsLeft(player.getUniqueId(), active), 1e-9);
    }
}

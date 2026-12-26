package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.bloodprice.BloodPrice;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.text.Rarity;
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

class BloodPriceTest {

    private ServerMock server;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private Activations active;
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final AtomicInteger ran = new AtomicInteger();
    private boolean fires = true;

    private Rune activeRune(String id) {
        Effect<RuneClickEvent> effect = Effect.builder(id, EffectTriggers.CLICK)
                .when(context -> fires)
                .does(context -> ran.incrementAndGet());
        return runes.register(Rune.active(
                new RuneItem(id, Rarity.COMMON, Material.PAPER, "test_rune"),
                effect.with(1, 1),
                Set.of(Fit.PICKAXE),
                null,
                RankValues.of(10, -2, 3)));
    }

    private ItemStack toolWith(Rune... all) {
        ItemStack tool = items.create(
                items.register(RuneItem.tool("blood_pick", Rarity.EPIC, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        for (Rune rune : all) {
            loadout.install(tool, rune, 1);
        }
        return tool;
    }

    private void click(Player player, ItemStack tool) {
        active.onClick(new RuneClickEvent(player, ClickType.RIGHT, tool));
    }

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = new ItemRegistry(plugin, ToolConfig.defaults());
        runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        loadout = new ToolLoadout(plugin, items, runes);
        CooldownService cooldowns = new CooldownService(player -> 0, now::get);
        active = new Activations(cooldowns);
        active.addClickSource(new ActiveRunes(loadout, stack -> false));
        active.priceWith(new BloodPrice(player -> true, 6, 0.5, cooldowns));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void noCooldownAndThreeHeartsPerClickWhateverTheNumberOfRunes() {
        Player player = server.addPlayer();
        ItemStack tool = toolWith(activeRune("one_rune"), activeRune("two_rune"), activeRune("three_rune"));

        click(player, tool);
        assertEquals(3, ran.get());
        assertEquals(14, player.getHealth());

        now.addAndGet(500);
        click(player, tool);
        assertEquals(6, ran.get());
        assertEquals(8, player.getHealth());
    }

    @Test
    void neverKillsAndNeverFiresWithThreeHeartsOrLess() {
        Player player = server.addPlayer();
        ItemStack tool = toolWith(activeRune("lone_rune"));
        player.setHealth(6);

        click(player, tool);
        assertEquals(0, ran.get());
        assertEquals(6, player.getHealth());

        player.setHealth(6.5);
        click(player, tool);
        assertEquals(1, ran.get());
        assertEquals(0.5, player.getHealth());
    }

    @Test
    void aClickThatDoesNothingIsFree() {
        Player player = server.addPlayer();
        ItemStack tool = toolWith(activeRune("idle_rune"));
        fires = false;

        click(player, tool);
        assertEquals(0, ran.get());
        assertEquals(20, player.getHealth());
        // and it did not start the 0.5 s wait
        fires = true;
        click(player, tool);
        assertEquals(1, ran.get());
    }

    @Test
    void atLeastHalfASecondBetweenTwoClicks() {
        Player player = server.addPlayer();
        ItemStack tool = toolWith(activeRune("fast_rune"));

        click(player, tool);
        now.addAndGet(499);
        click(player, tool);
        assertEquals(1, ran.get());
        assertEquals(14, player.getHealth());
    }

    @Test
    void anEchoIsFree() {
        Player player = server.addPlayer();
        ItemStack tool = toolWith(activeRune("echo_rune"));
        player.getInventory().setItemInMainHand(tool);
        Echoes echoes = new Echoes(p -> true, 1);
        active.echoWith(echoes);

        click(player, tool);
        echoes.tick(player);
        assertEquals(2, ran.get());
        assertEquals(14, player.getHealth());
    }
}

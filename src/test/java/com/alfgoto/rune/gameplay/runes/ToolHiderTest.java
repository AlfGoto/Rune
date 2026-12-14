package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.foundations.config.TraitConfig;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.traits.CopperOxidation;
import com.alfgoto.rune.text.Rarity;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The ToolHider: the held tool of an active hiding Rune is hidden, and the real model always comes back. */
class ToolHiderTest {

    private ServerMock server;
    private ItemRegistry items;
    private ToolLoadout loadout;
    private ToolHider hider;
    private PlayerMock player;
    private ItemStack tool;
    private ItemStack other;
    private final Set<UUID> active = new HashSet<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        items = new ItemRegistry(plugin, ToolConfig.defaults());
        RuneRegistry runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        loadout = new ToolLoadout(plugin, items, runes);
        hider = new ToolHider(plugin, loadout, items, new CopperOxidation(plugin, items, TraitConfig.defaults()));
        hider.activeWhen("hider", p -> active.contains(p.getUniqueId()));

        Rune hiding = runes.register(new Rune(
                new RuneItem("hider", Rarity.COMMON, Material.PAPER, "test_rune"),
                Effect.named("hider").with(1, 1), Set.of(Fit.SHOVEL)).hidesTool());
        tool = items.create(items.register(
                RuneItem.tool("hide_shovel", Rarity.RARE, ToolKind.SHOVEL, "test_rune", ToolSpec.DEFAULT)), 1);
        other = items.create(items.register(
                RuneItem.tool("plain_shovel", Rarity.RARE, ToolKind.SHOVEL, "test_rune", ToolSpec.DEFAULT)), 1);
        loadout.install(tool, hiding, 1);
        player = server.addPlayer();
        player.getInventory().setItem(0, tool);
        player.getInventory().setItem(1, other);
        player.getInventory().setHeldItemSlot(0);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private NamespacedKey model(int slot) {
        return player.getInventory().getItem(slot).getItemMeta().getItemModel();
    }

    @Test
    void nothingIsHiddenWhileTheRuneIsNotActive() {
        hider.sync(player);
        assertFalse(ToolHider.isHidden(player.getInventory().getItem(0)));
    }

    @Test
    void theHeldToolIsHiddenAndKeepsItsRunes() {
        active.add(player.getUniqueId());
        hider.sync(player);
        assertEquals(ToolHider.HIDDEN_MODEL, model(0));
        assertEquals(1, loadout.installed(player.getInventory().getItem(0)).size());
        assertTrue(items.of(player.getInventory().getItem(0)).isPresent());
    }

    @Test
    void theRealModelComesBackWhenTheRuneEnds() {
        NamespacedKey real = items.of(tool).map(i -> new NamespacedKey("rune", i.model())).orElseThrow();
        active.add(player.getUniqueId());
        hider.sync(player);
        active.clear();
        hider.sync(player);
        assertEquals(real, model(0));
    }

    @Test
    void switchingSlotShowsTheOldToolAndHidesTheNewOneIfItMatches() {
        active.add(player.getUniqueId());
        hider.sync(player);
        player.getInventory().setHeldItemSlot(1);
        hider.sync(player);
        assertFalse(ToolHider.isHidden(player.getInventory().getItem(0)));
        assertFalse(ToolHider.isHidden(player.getInventory().getItem(1))); // no hiding Rune on it
        player.getInventory().setHeldItemSlot(0);
        hider.sync(player);
        assertEquals(ToolHider.HIDDEN_MODEL, model(0));
    }

    @Test
    void aMovedToolIsRestored() {
        active.add(player.getUniqueId());
        hider.sync(player);
        player.getInventory().setItem(5, player.getInventory().getItem(0));
        player.getInventory().setItem(0, null);
        hider.sync(player);
        assertFalse(ToolHider.isHidden(player.getInventory().getItem(5)));
    }

    @Test
    void aLeftoverHiddenStackIsFixedOnJoin() {
        ItemStack stack = player.getInventory().getItem(1);
        stack.editMeta(meta -> meta.setItemModel(ToolHider.HIDDEN_MODEL));
        player.getInventory().setItem(1, stack);
        assertTrue(ToolHider.isHidden(player.getInventory().getItem(1)));
        hider.sync(player); // what the join listener runs
        assertFalse(ToolHider.isHidden(player.getInventory().getItem(1)));
    }

    @Test
    void aDroppedStackIsRestored() {
        active.add(player.getUniqueId());
        hider.sync(player);
        ItemStack dropped = player.getInventory().getItem(0).clone();
        assertTrue(ToolHider.isHidden(dropped));
        assertTrue(hider.restore(dropped));
        assertFalse(ToolHider.isHidden(dropped));
    }
}

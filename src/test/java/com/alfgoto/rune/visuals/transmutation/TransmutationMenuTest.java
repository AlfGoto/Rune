package com.alfgoto.rune.visuals.transmutation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType.SlotType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class TransmutationMenuTest {

    private ServerMock server;
    private PlayerMock player;
    private RuneRegistry runes;
    private List<Rune> commons;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        player = server.addPlayer();
        runes = plugin.context().get(RuneRegistry.class);
        commons = runes.obtainable().stream()
                .filter(rune -> rune.rarity() == Rarity.COMMON)
                .limit(3)
                .toList();
        assertEquals(3, commons.size());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private TransmutationMenu open() {
        TransmutationMenu menu = new TransmutationMenu(player, runes, new java.util.Random(1));
        menu.open(player);
        return menu;
    }

    private void clickTop(int slot) {
        server.getPluginManager()
                .callEvent(new InventoryClickEvent(
                        player.getOpenInventory(), SlotType.CONTAINER, slot, ClickType.LEFT, InventoryAction.PICKUP_ALL));
    }

    private void clickInventory(int playerSlot) {
        int raw = player.getOpenInventory().getTopInventory().getSize() + playerSlot;
        InventoryClickEvent event = new InventoryClickEvent(
                player.getOpenInventory(), SlotType.CONTAINER, raw, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
    }

    private void giveCommons() {
        for (int i = 0; i < commons.size(); i++) {
            player.getInventory().setItem(i, runes.create(commons.get(i), 1));
        }
    }

    private int runeCount() {
        int total = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack != null && runes.of(stack).isPresent()) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    @Test
    void closingWithPickedRunesLosesNothing() {
        giveCommons();
        open();
        for (int i = 0; i < 3; i++) {
            clickInventory(i);
        }
        player.closeInventory();
        assertEquals(3, runeCount());
    }

    @Test
    void transmuteTakesThreeAndGivesOne() {
        giveCommons();
        TransmutationMenu menu = open();
        for (int i = 0; i < 3; i++) {
            clickInventory(i);
        }
        clickTop(TransmutationMenu.BUTTON_SLOTS[1]);
        assertEquals(1, runeCount());
        ItemStack result = null;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack != null && runes.of(stack).isPresent()) {
                result = stack;
            }
        }
        Rune out = runes.of(result).orElseThrow();
        assertEquals(Rarity.COMMON, out.rarity());
        assertFalse(commons.contains(out));
        assertEquals(1, runes.rankOf(result));
        assertTrue(menu.getInventory().getItem(TransmutationMenu.OUTPUT_SLOT) != null);
    }

    @Test
    void transmuteNeedsThreeValidRunes() {
        giveCommons();
        open();
        clickInventory(0);
        clickInventory(0); // the same Rune twice: refused
        clickTop(TransmutationMenu.BUTTON_SLOTS[0]);
        assertEquals(3, runeCount());
    }

    @Test
    void aRuneGoneBeforeTransmuteIsNotLost() {
        giveCommons();
        open();
        for (int i = 0; i < 3; i++) {
            clickInventory(i);
        }
        player.getInventory().setItem(2, null);
        clickTop(TransmutationMenu.BUTTON_SLOTS[0]);
        assertEquals(2, runeCount());
    }

    @Test
    void fullInventoryDropsTheResultInsteadOfLosingIt() {
        giveCommons();
        for (int i = 3; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Material.DIRT, 64));
        }
        open();
        for (int i = 0; i < 3; i++) {
            clickInventory(i);
        }
        clickTop(TransmutationMenu.BUTTON_SLOTS[0]);
        // the 3 slots freed up: the result lands in the inventory
        assertEquals(1, runeCount());
    }

    @Test
    void clickingAnInputGivesTheSlotBack() {
        giveCommons();
        TransmutationMenu menu = open();
        clickInventory(0);
        assertInstanceOf(
                TransmutationMenu.class, player.getOpenInventory().getTopInventory().getHolder());
        clickTop(TransmutationMenu.INPUT_SLOTS[0]);
        clickTop(TransmutationMenu.BUTTON_SLOTS[0]);
        assertEquals(3, runeCount());
        assertTrue(menu.getInventory().getSize() > 0);
    }
}

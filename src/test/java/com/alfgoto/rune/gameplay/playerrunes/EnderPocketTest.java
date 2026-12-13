package com.alfgoto.rune.gameplay.playerrunes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.LoadoutChange;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.storage.ItemStackCodec;
import com.alfgoto.rune.storage.PdcPlayerStorage;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The ItemStack text codec used by Ender Pocket to keep the extra rows. */
class EnderPocketTest {

    private RunePlugin plugin;

    @BeforeEach
    void setUp() {
        var server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        playerId = server.addPlayer().getUniqueId();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void codecKeepsItemsAndEmptySlots() {
        ItemStack[] items = new ItemStack[27];
        items[0] = new ItemStack(Material.DIAMOND, 5);
        items[26] = new ItemStack(Material.STONE, 64);
        ItemStack[] back = ItemStackCodec.decode(ItemStackCodec.encode(items));
        assertEquals(27, back.length);
        assertEquals(new ItemStack(Material.DIAMOND, 5), back[0]);
        assertEquals(new ItemStack(Material.STONE, 64), back[26]);
        assertEquals(Material.AIR, back[1] == null ? Material.AIR : back[1].getType());
    }

    private java.util.UUID playerId;

    private final Rune rune = new Rune(
            new RuneItem(PlayerRuneIds.ENDER_POCKET, Rarity.RARE, Material.PAPER, "test_rune"),
            Effect.named(PlayerRuneIds.ENDER_POCKET).with(1, 1),
            Set.of(Fit.PLAYER));

    private EnderPocket pocket(PlayerStorage storage) {
        return new EnderPocket(plugin, null, storage, rank -> rank <= 0 ? 0 : rank);
    }

    private void store(PlayerStorage storage, int slot) {
        ItemStack[] items = new ItemStack[27];
        items[slot] = new ItemStack(Material.DIAMOND);
        storage.set(playerId, EnderPocket.KEY, ItemStackCodec.encode(items));
    }

    @Test
    void removalIsRefusedWhileExtraRowsHoldItems() {
        PlayerStorage storage = new PdcPlayerStorage(plugin);
        store(storage, 12);
        assertTrue(pocket(storage).guard(new LoadoutChange(playerId, null, rune, 3, 0)).isPresent());
    }

    @Test
    void loweringIsRefusedOnlyIfTheLostRowsHoldItems() {
        PlayerStorage storage = new PdcPlayerStorage(plugin);
        store(storage, 12); // row 2 (slots 9-17)
        EnderPocket pocket = pocket(storage);
        assertTrue(pocket.guard(new LoadoutChange(playerId, null, rune, 3, 1)).isPresent());
        assertTrue(pocket.guard(new LoadoutChange(playerId, null, rune, 3, 2)).isEmpty());
    }

    @Test
    void removalIsAllowedOnceTheRowsAreEmpty() {
        PlayerStorage storage = new PdcPlayerStorage(plugin);
        assertTrue(pocket(storage).guard(new LoadoutChange(playerId, null, rune, 3, 0)).isEmpty());
        storage.set(playerId, EnderPocket.KEY, ItemStackCodec.encode(new ItemStack[27]));
        assertTrue(pocket(storage).guard(new LoadoutChange(playerId, null, rune, 3, 0)).isEmpty());
    }
}

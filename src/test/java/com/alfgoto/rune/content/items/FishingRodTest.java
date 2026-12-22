package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveRunes;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Rune rods (docs/jobs/fishing.md, "Rods"): a kind of Rune Tool on the vanilla fishing rod. */
class FishingRodTest {

    private ServerMock server;
    private RuneRegistry runes;
    private ToolLoadout loadout;
    private BrokenToolListener broken;
    private ActiveRunes active;
    private PlayerMock player;
    private ItemStack rod;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
        broken = plugin.context().get(BrokenToolListener.class);
        active = plugin.context().get(ActiveRunes.class);
        player = server.addPlayer();
        player.getInventory().setItemInMainHand(items.create(items.get("test_fishing_rod"), 1));
        rod = player.getInventory().getItemInMainHand();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** One reel-in costing {@code damage} durability, as the server does it. */
    private void wear(int damage) {
        PlayerItemDamageEvent event = new PlayerItemDamageEvent(player, rod, damage);
        server.getPluginManager().callEvent(event);
        if (!event.isCancelled()) {
            rod.editMeta(Damageable.class, meta -> meta.setDamage(meta.getDamage() + event.getDamage()));
        }
    }

    private PlayerInteractEvent rightClick() {
        PlayerInteractEvent event = new PlayerInteractEvent(
                player, Action.RIGHT_CLICK_AIR, rod, null, BlockFace.UP, EquipmentSlot.HAND);
        server.getPluginManager().callEvent(event);
        server.getScheduler().performOneTick();
        return event;
    }

    @Test
    void theRodIsAVanillaFishingRodThatCasts() {
        assertEquals(Material.FISHING_ROD, rod.getType());
        assertNotEquals(Event.Result.DENY, rightClick().useItemInHand());
    }

    @Test
    void onlyRunesThatFitARodInstall() {
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                loadout.install(rod, runes.find("test_active_rune").orElseThrow(), 1));
        assertEquals(
                ToolLoadout.Result.DOES_NOT_FIT,
                loadout.install(rod, runes.find("efficiency").orElseThrow(), 1));
    }

    @Test
    void itWearsOutAndBecomesBrokenInsteadOfVanishing() {
        loadout.install(rod, runes.find("test_active_rune").orElseThrow(), 1);
        assertTrue(active.hasActiveRune(rod));
        wear(2);
        wear(2);
        assertFalse(broken.isBroken(rod));
        wear(2);
        assertTrue(broken.isBroken(rod));
        assertEquals(1, rod.getAmount());
        assertEquals(1, loadout.installed(rod).size(), "a Broken rod keeps its Runes");
        assertEquals(Event.Result.DENY, rightClick().useItemInHand(), "a Broken rod cannot cast");
        assertFalse(active.hasActiveRune(rod));
    }
}

package com.alfgoto.rune.gameplay.woodcutting;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import org.bukkit.event.entity.EntityPotionEffectEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.Material;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ChorusAxeListenerTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        server.getScheduler().performOneTick();
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void holdChorusAxe() {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        player.getInventory().setItemInMainHand(items.create(items.get("chorus_axe"), 1));
    }

    private EntityPotionEffectEvent levitate(EntityPotionEffectEvent.Cause cause) {
        EntityPotionEffectEvent event = new EntityPotionEffectEvent(
                player, null, new PotionEffect(PotionEffectType.LEVITATION, 200, 0), null, cause,
                EntityPotionEffectEvent.Action.ADDED, false);
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void shulkerLevitationIsCancelledWhileTheAxeIsHeld() {
        holdChorusAxe();
        assertTrue(levitate(EntityPotionEffectEvent.Cause.ATTACK).isCancelled());
    }

    @Test
    void otherLevitationStays() {
        holdChorusAxe();
        assertFalse(levitate(EntityPotionEffectEvent.Cause.POTION_DRINK).isCancelled());
    }

    @Test
    void shulkerLevitationStaysWithoutTheAxe() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND_AXE));
        assertFalse(levitate(EntityPotionEffectEvent.Cause.ATTACK).isCancelled());
    }

    @Test
    void noSlowFallingOutsideTheEnd() {
        holdChorusAxe();
        server.getScheduler().performTicks(25);
        assertNull(player.getPotionEffect(PotionEffectType.SLOW_FALLING));
    }
}

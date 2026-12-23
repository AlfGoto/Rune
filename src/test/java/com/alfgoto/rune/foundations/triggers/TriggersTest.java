package com.alfgoto.rune.foundations.triggers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class TriggersTest {

    private ServerMock server;
    private Triggers triggers;
    private PlayerMock player;
    private final List<RuneBlockBreakEvent> breaks = new ArrayList<>();
    private final List<RuneClickEvent> clicks = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        Plugin plugin = MockBukkit.createMockPlugin();
        triggers = new Triggers(server);
        player = server.addPlayer();
        server.getPluginManager().registerEvents(triggers, plugin);
        server.getPluginManager().registerEvents(new Collector(), plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Block stone() {
        Block block = player.getWorld().getBlockAt(0, 64, 0);
        block.setType(Material.STONE);
        return block;
    }

    @Test
    void playerBreakWithToolIsTool() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_PICKAXE));
        server.getPluginManager().callEvent(new BlockBreakEvent(stone(), player));
        assertEquals(1, breaks.size());
        assertEquals(BreakCause.TOOL, breaks.get(0).cause());
    }

    @Test
    void playerBreakWithEmptyHandIsHand() {
        server.getPluginManager().callEvent(new BlockBreakEvent(stone(), player));
        assertEquals(BreakCause.HAND, breaks.get(0).cause());
    }

    @Test
    void breakInsideEffectIsEffect() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_PICKAXE));
        triggers.asEffect(() -> server.getPluginManager().callEvent(new BlockBreakEvent(stone(), player)));
        server.getPluginManager().callEvent(new BlockBreakEvent(stone(), player));
        assertEquals(BreakCause.EFFECT, breaks.get(0).cause());
        assertEquals(BreakCause.TOOL, breaks.get(1).cause());
    }

    @Test
    void cancelledBreakIsIgnored() {
        BlockBreakEvent event = new BlockBreakEvent(stone(), player);
        event.setCancelled(true);
        server.getPluginManager().callEvent(event);
        assertTrue(breaks.isEmpty());
    }

    @Test
    void rightClickInAirFires() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_SWORD));
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        assertEquals(1, clicks.size());
        assertEquals(ClickType.RIGHT, clicks.get(0).click());
        assertEquals(Material.WOODEN_SWORD, clicks.get(0).item().getType());
    }

    @Test
    void rightClickOnABlockFires() {
        interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        assertEquals(1, clicks.size());
    }

    @Test
    void leftClicksAndOffHandEventsAreIgnored() {
        interact(Action.LEFT_CLICK_AIR, EquipmentSlot.HAND, null);
        interact(Action.LEFT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.OFF_HAND, null);
        assertTrue(clicks.isEmpty());
    }

    @Test
    void oneClickFiresOnceEvenWithABlockAndAnAirEvent() {
        interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        assertEquals(1, clicks.size());
        server.getScheduler().performOneTick();
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        assertEquals(2, clicks.size());
    }

    @Test
    void offHandItemWithItsOwnUseBlocksTheSkill() {
        player.getInventory().setItemInOffHand(new ItemStack(Material.TORCH));
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        assertTrue(clicks.isEmpty());
        player.getInventory().setItemInOffHand(new ItemStack(Material.STICK));
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        assertEquals(1, clicks.size());
    }

    @Test
    void registeredOffHandItemBlocksTheSkill() {
        triggers.addOffHandItem(item -> item.getType() == Material.STICK);
        player.getInventory().setItemInOffHand(new ItemStack(Material.STICK));
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        assertTrue(clicks.isEmpty());
    }

    @Test
    void interactableBlocksStayVanilla() {
        Block chest = player.getWorld().getBlockAt(2, 64, 0);
        chest.setType(Material.CHEST);
        interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, chest);
        assertTrue(clicks.isEmpty());
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        assertEquals(1, clicks.size());
    }

    @Test
    void crossbowFiresWithRocketsInTheOffHand() {
        holds(Material.CROSSBOW, Material.FIREWORK_ROCKET);
        player.setSneaking(true);
        PlayerInteractEvent air = interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        server.getScheduler().performOneTick();
        PlayerInteractEvent block = interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        assertEquals(2, clicks.size());
        // The crossbow keeps its own use: holding the click still loads the rocket, as with bolts.
        assertEquals(Event.Result.DEFAULT, air.useItemInHand());
        assertEquals(Event.Result.DEFAULT, block.useItemInHand());
    }

    @Test
    void offHandRocketOfACrossbowIsNeverLaunched() {
        holds(Material.CROSSBOW, Material.FIREWORK_ROCKET);
        for (boolean sneaking : List.of(true, false)) {
            player.setSneaking(sneaking);
            assertEquals(Event.Result.DENY,
                    interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.OFF_HAND, null).useItemInHand());
            assertEquals(Event.Result.DENY,
                    interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.OFF_HAND, stone()).useItemInHand());
        }
        assertTrue(clicks.isEmpty());
    }

    @Test
    void otherWeaponsLeaveOffHandRocketsAlone() {
        for (Material item : List.of(Material.WOODEN_PICKAXE, Material.WOODEN_SWORD, Material.BOW)) {
            holds(item, Material.FIREWORK_ROCKET);
            for (boolean sneaking : List.of(true, false)) {
                player.setSneaking(sneaking);
                interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
                interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
                assertEquals(Event.Result.DEFAULT,
                        interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.OFF_HAND, stone()).useItemInHand());
            }
            assertTrue(clicks.isEmpty(), "the rocket keeps its use with " + item);
        }
    }

    @Test
    void crossbowWithAnotherOffHandItemStillFiresNothing() {
        holds(Material.CROSSBOW, Material.SHIELD);
        player.setSneaking(true);
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        assertTrue(clicks.isEmpty());
    }

    private void holds(Material mainHand, Material offHand) {
        player.getInventory().setItemInMainHand(new ItemStack(mainHand));
        player.getInventory().setItemInOffHand(new ItemStack(offHand));
    }

    @Test
    void sneakingIsAPlainTool() {
        player.setSneaking(true);
        interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
        assertTrue(clicks.isEmpty());
    }

    @Test
    void bowFiresOnlyOnSneakRightClick() {
        for (Material bow : List.of(Material.BOW, Material.CROSSBOW)) {
            clicks.clear();
            player.getInventory().setItemInMainHand(new ItemStack(bow));
            player.setSneaking(false);
            interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
            assertTrue(clicks.isEmpty(), "plain right-click draws the " + bow);
            server.getScheduler().performOneTick();
            player.setSneaking(true);
            interact(Action.RIGHT_CLICK_AIR, EquipmentSlot.HAND, null);
            assertEquals(1, clicks.size(), "sneak + right-click fires on the " + bow);
            server.getScheduler().performOneTick();
        }
    }

    @Test
    void bowClickOnABlockIsNeverCancelled() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.BOW));
        triggers.addClickUse((p, tool) -> true);
        player.setSneaking(true);
        PlayerInteractEvent event = interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        assertEquals(Event.Result.DEFAULT, event.useItemInHand());
        assertEquals(1, clicks.size());
    }

    @Test
    void blockClickIsCancelledOnlyWhenTheToolHasSomethingToFire() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.WOODEN_AXE));
        PlayerInteractEvent plain = interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        assertEquals(Event.Result.ALLOW, plain.useInteractedBlock());
        server.getScheduler().performOneTick();
        triggers.addClickUse((p, tool) -> tool.getType() == Material.WOODEN_AXE);
        PlayerInteractEvent used = interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        assertEquals(Event.Result.DENY, used.useInteractedBlock());
        server.getScheduler().performOneTick();
        player.setSneaking(true);
        PlayerInteractEvent sneaking = interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        assertEquals(Event.Result.ALLOW, sneaking.useInteractedBlock(), "sneaking strips a log again");
    }

    @Test
    void rodOnlyCastsOnRightClickAndFiresOnSneakRightClick() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.FISHING_ROD));
        triggers.addClickUse((p, tool) -> true);
        PlayerInteractEvent cast = interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        assertTrue(clicks.isEmpty(), "plain right-click only casts");
        assertEquals(Event.Result.DEFAULT, cast.useItemInHand());
        server.getScheduler().performOneTick();
        player.setSneaking(true);
        PlayerInteractEvent sneaking = interact(Action.RIGHT_CLICK_BLOCK, EquipmentSlot.HAND, stone());
        assertEquals(1, clicks.size(), "sneak + right-click fires on a rod");
        assertEquals(Event.Result.DEFAULT, sneaking.useItemInHand(), "never cancelled, like a bow");
    }

    private PlayerInteractEvent interact(Action action, EquipmentSlot hand, Block block) {
        PlayerInteractEvent event = new PlayerInteractEvent(
                player, action, player.getInventory().getItemInMainHand(), block, BlockFace.UP, hand);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private final class Collector implements Listener {
        @EventHandler
        void onBreak(RuneBlockBreakEvent event) {
            breaks.add(event);
        }

        @EventHandler
        void onClick(RuneClickEvent event) {
            clicks.add(event);
        }
    }
}

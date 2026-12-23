package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** A Laser Rune crossbow with rockets in the off-hand: the beam fires, the rocket is not launched. */
class LaserCrossbowRocketsTest {

    private ServerMock server;
    private RunePlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void theBeamFiresAndTheRocketStays() {
        PlayerMock player = server.addPlayer();
        // MockBukkit has no block ray trace: here nothing stops a beam.
        WorldMock world = new WorldMock() {
            @Override
            public RayTraceResult rayTraceBlocks(
                    Location start, Vector direction, double range, FluidCollisionMode fluids, boolean passable) {
                return null;
            }
        };
        world.setName("laser");
        server.addWorld(world);
        player.teleport(new Location(world, 0, 70, 0));

        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack crossbow = items.create(items.get("siege_crossbow"), 1);
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                plugin.context()
                        .get(ToolLoadout.class)
                        .install(crossbow, plugin.context().get(RuneRegistry.class).get("laser"), 1));
        player.getInventory().setItemInMainHand(crossbow);
        player.getInventory().setItemInOffHand(new ItemStack(Material.FIREWORK_ROCKET, 5));

        PlayerInteractEvent main = click(player, EquipmentSlot.HAND);
        PlayerInteractEvent off = click(player, EquipmentSlot.OFF_HAND);

        assertTrue(plugin.context().get(CooldownService.class).remaining(player.getUniqueId(), "laser") > 0);
        assertEquals(Event.Result.DENY, main.useItemInHand());
        assertEquals(Event.Result.DENY, off.useItemInHand());
        assertEquals(5, player.getInventory().getItemInOffHand().getAmount());
    }

    private PlayerInteractEvent click(PlayerMock player, EquipmentSlot hand) {
        ItemStack used = hand == EquipmentSlot.HAND
                ? player.getInventory().getItemInMainHand()
                : player.getInventory().getItemInOffHand();
        PlayerInteractEvent event =
                new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR, used, null, BlockFace.SELF, hand);
        server.getPluginManager().callEvent(event);
        return event;
    }
}

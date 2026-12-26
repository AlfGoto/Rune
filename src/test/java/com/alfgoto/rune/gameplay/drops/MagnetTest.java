package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class MagnetTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private World world;
    private ItemRegistry items;
    private RuneRegistry runes;
    private ToolLoadout loadout;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("magnet");
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        loadout = plugin.context().get(ToolLoadout.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void hold(int rank) {
        ItemStack pick = items.create(
                items.register(RuneItem.tool(
                        "magnet_pick_" + rank, Rarity.LEGENDARY, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT)),
                1);
        if (rank > 0) {
            assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(pick, runes.get("magnet"), rank));
        }
        player.getInventory().setItemInMainHand(pick);
    }

    private int count(Material material) {
        int total = 0;
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack != null && stack.getType() == material) {
                total += stack.getAmount();
            }
        }
        return total;
    }

    private BlockDropItemEvent drops(Block block, List<Item> dropped) {
        BlockDropItemEvent event = new BlockDropItemEvent(block, block.getState(), player, new ArrayList<>(dropped));
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void theRuneHasTheDocsValues() {
        var magnet = runes.get("magnet");
        assertEquals(Rarity.UNCOMMON, magnet.item().rarity());
        assertEquals(6, magnet.effect().valueAt(1));
        assertEquals(1, magnet.maxRank().orElseThrow());
    }

    @Test
    void dropsGoToTheInventoryWithMagnet() {
        hold(1);
        Block block = world.getBlockAt(0, 10, 0);
        Item dropped = world.dropItem(block.getLocation(), new ItemStack(Material.COBBLESTONE, 3));
        drops(block, List.of(dropped));
        assertEquals(3, count(Material.COBBLESTONE));
    }

    @Test
    void withoutMagnetNothingIsPulled() {
        hold(0);
        Block block = world.getBlockAt(0, 10, 0);
        Item dropped = world.dropItem(block.getLocation(), new ItemStack(Material.COBBLESTONE, 3));
        drops(block, List.of(dropped));
        assertEquals(0, count(Material.COBBLESTONE));
    }

    private Item ownDrop(PlayerMock owner, double x, Material material, int amount) {
        return DropOwner.drop(owner, new Location(world, x, 10.5, 0.5), new ItemStack(material, amount));
    }

    @Test
    void ownItemsInTheRadiusArePulled() {
        hold(1); // radius 6
        Block block = world.getBlockAt(0, 10, 0);
        Item near = ownDrop(player, 5.5, Material.DIAMOND, 2);
        Item far = ownDrop(player, 8.5, Material.EMERALD, 1);
        drops(block, List.of());
        server.getScheduler().performOneTick(); // the sweep runs on the next tick
        assertEquals(2, count(Material.DIAMOND));
        assertTrue(near.isDead() || !near.isValid());
        assertEquals(0, count(Material.EMERALD)); // outside the radius
        assertFalse(far.isDead());
    }

    @Test
    void deathDropsAndOldItemsStay() {
        hold(1);
        Block block = world.getBlockAt(0, 10, 0);
        Item death = world.dropItem(new Location(world, 2.5, 10.5, 0.5), new ItemStack(Material.DIAMOND_SWORD));
        Item old = world.dropItem(new Location(world, 3.5, 10.5, 0.5), new ItemStack(Material.COAL, 4));
        drops(block, List.of());
        server.getScheduler().performOneTick();
        assertEquals(0, count(Material.DIAMOND_SWORD));
        assertEquals(0, count(Material.COAL));
        assertFalse(death.isDead());
        assertFalse(old.isDead());
    }

    @Test
    void aFriendsItemsAndCacheStay() {
        hold(1);
        PlayerMock friend = server.addPlayer();
        Block block = world.getBlockAt(0, 10, 0);
        Item cache = ownDrop(friend, 2.5, Material.CHEST, 1);
        Item find = ownDrop(friend, 3.5, Material.EMERALD, 1);
        Item mine = ownDrop(player, 4.5, Material.CHEST, 1);
        drops(block, List.of());
        server.getScheduler().performOneTick();
        assertEquals(1, count(Material.CHEST)); // only the own one
        assertEquals(0, count(Material.EMERALD));
        assertFalse(cache.isDead());
        assertFalse(find.isDead());
        assertTrue(mine.isDead() || !mine.isValid());
    }

    @Test
    void claimedVanillaDropsBelongToThePlayer() {
        hold(1);
        Block block = world.getBlockAt(0, 10, 0);
        Item[] spawned = new Item[1];
        DropOwner.claim(player, () -> {
            spawned[0] = world.dropItem(new Location(world, 1.5, 10.5, 0.5), new ItemStack(Material.APPLE));
            // The mock may not fire the spawn event itself: firing it twice only marks twice.
            server.getPluginManager().callEvent(new org.bukkit.event.entity.ItemSpawnEvent(spawned[0]));
        });
        drops(block, List.of());
        server.getScheduler().performOneTick();
        assertEquals(1, count(Material.APPLE));
    }

    @Test
    void twoPlayersBreakingTogetherOnlyGetTheirOwnDrops() {
        hold(1);
        PlayerMock friend = server.addPlayer();
        Block block = world.getBlockAt(0, 10, 0);
        Item mine = ownDrop(player, 2.5, Material.DIAMOND, 1);
        Item theirs = ownDrop(friend, 3.5, Material.EMERALD, 1);
        drops(block, List.of());
        server.getScheduler().performOneTick();
        assertEquals(1, count(Material.DIAMOND));
        assertEquals(0, count(Material.EMERALD));
        assertTrue(mine.isDead() || !mine.isValid());
        assertFalse(theirs.isDead());
    }

    @Test
    void stacksOfDifferentOwnersDoNotMerge() {
        PlayerMock friend = server.addPlayer();
        Item mine = ownDrop(player, 2.5, Material.COAL, 1);
        Item theirs = ownDrop(friend, 2.5, Material.COAL, 1);
        var different = new ItemMergeEvent(mine, theirs);
        server.getPluginManager().callEvent(different);
        assertTrue(different.isCancelled());
        var same = new ItemMergeEvent(mine, ownDrop(player, 2.5, Material.COAL, 1));
        server.getPluginManager().callEvent(same);
        assertFalse(same.isCancelled());
    }

    @Test
    void ownOlderAndThrownItemsStay() {
        hold(1);
        Block block = world.getBlockAt(0, 10, 0);
        Item older = ownDrop(player, 2.5, Material.DIAMOND, 1);
        older.setTicksLived(100);
        Item thrown = ownDrop(player, 3.5, Material.EMERALD, 1);
        thrown.setThrower(player.getUniqueId());
        drops(block, List.of());
        server.getScheduler().performOneTick();
        assertEquals(0, count(Material.DIAMOND));
        assertEquals(0, count(Material.EMERALD));
        assertFalse(older.isDead());
        assertFalse(thrown.isDead());
    }
}

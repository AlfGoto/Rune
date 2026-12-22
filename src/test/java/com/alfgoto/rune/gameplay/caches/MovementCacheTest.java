package com.alfgoto.rune.gameplay.caches;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.MovementMode;
import com.alfgoto.rune.text.Rarity;
import java.util.Arrays;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Item;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Where a dropped Cache goes: the inventory for movement, the spot of the action for every other Job. */
class MovementCacheTest {

    /** Enough Job XP for a certain Cache. */
    private static final double CERTAIN = 1_000_000;

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private Caches caches;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        // Nor setUnlimitedLifetime, which keeps a dropped Cache from despawning.
        ItemSpawnEvent.getHandlerList().unregister(plugin);
        player = server.addPlayer();
        caches = plugin.context().get(Caches.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Job job(String id) {
        return plugin.context().get(JobRegistry.class).registry().get(id);
    }

    private void move() {
        server.getPluginManager().callEvent(JobActionEvent.movement(
                player, job("agility"), CERTAIN, player.getLocation(), MovementMode.WALK, 10, true));
    }

    private List<ItemStack> cachesInInventory() {
        return Arrays.stream(player.getInventory().getContents())
                .filter(stack -> caches.rarityOf(stack).isPresent())
                .toList();
    }

    private List<ItemStack> itemsOnTheGround() {
        return player.getWorld().getEntitiesByClass(Item.class).stream()
                .map(Item::getItemStack)
                .toList();
    }

    @Test
    void aMovementCacheGoesIntoTheInventoryWithASound() {
        move();

        List<ItemStack> given = cachesInInventory();
        assertEquals(1, given.size());
        assertEquals(Rarity.COMMON, caches.rarityOf(given.getFirst()).orElseThrow());
        assertEquals("agility", caches.jobOf(given.getFirst()).orElseThrow());
        assertEquals(List.of(), itemsOnTheGround());
        player.assertSoundHeard(Sound.BLOCK_VAULT_EJECT_ITEM);
    }

    @Test
    void aFullInventoryDropsTheMovementCacheAtTheFeet() {
        ItemStack[] full = new ItemStack[player.getInventory().getContents().length];
        Arrays.setAll(full, slot -> new ItemStack(Material.DIRT, 64));
        player.getInventory().setContents(full);

        move();

        assertEquals(List.of(), cachesInInventory());
        assertEquals(1, itemsOnTheGround().size());
        assertEquals("agility", caches.jobOf(itemsOnTheGround().getFirst()).orElseThrow());
        Item dropped = player.getWorld().getEntitiesByClass(Item.class).iterator().next();
        assertEquals(0, dropped.getLocation().distance(player.getLocation()), 1.5);
    }

    @Test
    void anotherJobStillDropsItsCacheWhereTheActionHappened() {
        var block = player.getWorld().getBlockAt(20, 70, 20);

        // Only the Cache listener: Quests would check the Places of the block, which MockBukkit cannot.
        var rules = plugin.context().get(CacheDrops.class);
        new CacheDropListener(caches, rules, () -> 0, plugin.context().get(ItemRegistry.class),
                        plugin.context().get(ActiveEffects.class))
                .onJobAction(new JobActionEvent(player, job("mining"), CERTAIN, block, null));

        assertEquals(List.of(), cachesInInventory());
        assertEquals(1, itemsOnTheGround().size());
        assertEquals("mining", caches.jobOf(itemsOnTheGround().getFirst()).orElseThrow());
        Item dropped = player.getWorld().getEntitiesByClass(Item.class).iterator().next();
        assertEquals(0, dropped.getLocation().distance(block.getLocation().add(0.5, 0.5, 0.5)), 1.5);
    }
}

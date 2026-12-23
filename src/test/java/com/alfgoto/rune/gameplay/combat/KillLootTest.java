package com.alfgoto.rune.gameplay.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Smelt and Magnet on the loot of a kill, read from the weapon that made it. */
class KillLootTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        server.getScheduler().performOneTick();
        server.addRecipe(new FurnaceRecipe(
                new NamespacedKey("test", "beef"), new ItemStack(Material.COOKED_BEEF), Material.BEEF, 0, 200));
        server.addRecipe(new FurnaceRecipe(
                new NamespacedKey("test", "sword"), new ItemStack(Material.IRON_NUGGET), Material.IRON_SWORD, 0, 200));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** The drops left after a kill with a Kingsblade that has {@code rune} at its Max Rank. */
    private List<ItemStack> kill(String rune, ItemStack... loot) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        ItemStack sword = items.create(items.get("kingsblade"), 1);
        var installed = runes.get(rune);
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                plugin.context().get(ToolLoadout.class).install(sword, installed, installed.maxRank().orElseThrow()));
        player.getInventory().setItemInMainHand(sword);
        Zombie mob = (Zombie) player.getWorld().spawnEntity(player.getLocation(), EntityType.ZOMBIE);
        DamageSource source = DamageSource.builder(DamageType.PLAYER_ATTACK)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        mob.setLastDamageCause(new EntityDamageByEntityEvent(player, mob, DamageCause.ENTITY_ATTACK, source, 5.0));
        mob.setKiller(player);
        List<ItemStack> drops = new ArrayList<>(List.of(loot));
        server.getPluginManager().callEvent(new EntityDeathEvent(mob, source, drops));
        return drops;
    }

    @Test
    void magnetSendsTheLootToTheKiller() {
        assertTrue(kill("magnet", new ItemStack(Material.ROTTEN_FLESH, 2)).isEmpty());
        assertTrue(player.getInventory().contains(Material.ROTTEN_FLESH, 2));
    }

    @Test
    void magnetLeavesOlderItemsOnTheGround() {
        // Death drops have no thrower: only their age tells them from the loot of the kill.
        Item old = player.getWorld().dropItem(player.getLocation(), new ItemStack(Material.DIAMOND));
        old.setTicksLived(200);
        Item fresh = player.getWorld().dropItem(player.getLocation(), new ItemStack(Material.EMERALD));
        kill("magnet");
        server.getScheduler().performOneTick();
        assertTrue(old.isValid());
        assertFalse(fresh.isValid());
        assertTrue(player.getInventory().contains(Material.EMERALD));
    }

    @Test
    void smeltCooksRawFoodOnly() {
        boolean cooked = false;
        for (int i = 0; i < 40; i++) { // the chance is under 100%
            List<ItemStack> drops = kill("smelt", new ItemStack(Material.BEEF, 3), new ItemStack(Material.IRON_SWORD));
            assertEquals(3, drops.get(0).getAmount());
            assertEquals(Material.IRON_SWORD, drops.get(1).getType());
            cooked |= drops.get(0).getType() == Material.COOKED_BEEF;
        }
        assertTrue(cooked);
    }
}

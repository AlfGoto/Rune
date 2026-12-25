package com.alfgoto.rune.gameplay.bearers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import java.util.Arrays;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Item;
import org.bukkit.entity.Mob;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Reward of Rune Bearers (docs/rune-bearers/reward.md). */
class BearerRewardTest {

    private ServerMock server;
    private WorldMock world;
    private RuneRegistry runes;
    private BearerReward reward;
    private long tick;
    private Mob bearer;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("far");
        runes = plugin.context().get(RuneRegistry.class);
        RuneBearers bearers = plugin.context().get(RuneBearers.class);
        reward = new BearerReward(runes, 60, () -> tick);
        bearer = (Mob) world.spawnEntity(new Location(world, 0, 64, 0), EntityType.ZOMBIE);
        bearers.make(bearer, bearers.ability("zap").orElseThrow(), 2);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack runeOf(PlayerMock player) {
        return Arrays.stream(player.getInventory().getContents())
                .filter(stack -> stack != null && runes.of(stack).isPresent())
                .findFirst()
                .orElse(null);
    }

    @Test
    void everyoneWhoHelpedInTimeGetsTheRuneAtItsRank() {
        PlayerMock one = server.addPlayer();
        PlayerMock two = server.addPlayer();
        PlayerMock late = server.addPlayer();
        reward.hurt(bearer, late, null);
        tick = 61 * 20;
        reward.hurt(bearer, one, null);
        reward.hurt(bearer, null, two); // fire or a wound
        assertEquals(2, reward.died(bearer));
        for (PlayerMock player : new PlayerMock[] {one, two}) {
            ItemStack stack = runeOf(player);
            assertEquals("zap", runes.of(stack).orElseThrow().id());
            assertEquals(2, runes.rankOf(stack));
        }
        assertEquals(null, runeOf(late));
    }

    @Test
    void fullInventoryDropsAtTheirFeet() {
        PlayerMock player = server.addPlayer();
        for (int i = 0; i < 36; i++) {
            player.getInventory().setItem(i, new ItemStack(Material.DIRT, 64));
        }
        reward.hurt(bearer, player, null);
        assertEquals(1, reward.died(bearer));
        assertTrue(world.getEntitiesByClass(Item.class).stream()
                .anyMatch(item -> runes.of(item.getItemStack()).isPresent()));
    }

    @Test
    void aStaleKillerGetsNoCreditForLava() {
        PlayerMock player = server.addPlayer();
        BearerRewardListener listener = new BearerRewardListener(reward);
        listener.recordWound(
                new EntityDamageEvent(bearer, EntityDamageEvent.DamageCause.LAVA, DamageSource.builder(DamageType.LAVA).build(), 4), player);
        assertEquals(0, reward.died(bearer));
        assertEquals(null, runeOf(player));
    }

    @Test
    void fireCreditsTheKiller() {
        PlayerMock player = server.addPlayer();
        BearerRewardListener listener = new BearerRewardListener(reward);
        listener.recordWound(
                new EntityDamageEvent(bearer, EntityDamageEvent.DamageCause.FIRE_TICK, DamageSource.builder(DamageType.ON_FIRE).build(), 1), player);
        assertEquals(1, reward.died(bearer));
    }

    @Test
    void aDeathWithNoPlayerDamageDropsNothing() {
        PlayerMock player = server.addPlayer();
        assertEquals(0, reward.died(bearer));
        assertEquals(null, runeOf(player));
        assertTrue(world.getEntitiesByClass(Item.class).isEmpty());
    }
}

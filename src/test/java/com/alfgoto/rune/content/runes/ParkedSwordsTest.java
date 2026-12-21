package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** The parked Flying Sword: the maths, and that the sword is never lost or doubled (docs/jobs/combat-archery.md). */
class ParkedSwordsTest {

    private ServerMock server;
    private PlayerMock player;
    private ParkedSwords parks;
    private AtomicInteger removed;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        player = server.addPlayer();
        parks = new ParkedSwords(MockBukkit.createMockPlugin());
        removed = new AtomicInteger();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack sword() {
        return new ItemStack(Material.IRON_SWORD);
    }

    private void park(ItemStack sword) {
        parks.adopt(player.getUniqueId(), sword, removed::incrementAndGet, () -> true);
    }

    private PlayerDeathEvent death(List<ItemStack> drops) {
        return new PlayerDeathEvent(
                player, DamageSource.builder(DamageType.GENERIC).build(), drops, 0, "died");
    }

    private int count(Material material) {
        return Arrays.stream(player.getInventory().getContents())
                .filter(stack -> stack != null && stack.getType() == material)
                .mapToInt(ItemStack::getAmount)
                .sum();
    }

    @Test
    void theTopSurfaceIsTheGapBelowTheFeet() {
        assertEquals(4.46, ParkedSwords.surfaceY(4.56, 0.1), 1e-9);
        assertEquals(4.46 - 0.6, ParkedSwords.partY(4.46, 0.6), 1e-9);
        // The sword's plane is scale / 16 thick: its centre is half of it under the surface.
        assertEquals(4.46 - 3.0 / 32.0, ParkedSwords.displayY(4.46, 3.0f), 1e-9);
    }

    @Test
    void aUsedSwordIsStillTheSameSword() {
        ItemStack used = sword();
        used.editMeta(Damageable.class, meta -> meta.setDamage(40));
        assertTrue(ParkedSwords.sameSword(used, sword()));
        assertFalse(ParkedSwords.sameSword(new ItemStack(Material.DIAMOND_SWORD), sword()));
        assertFalse(ParkedSwords.sameSword(null, sword()));
    }

    @Test
    void takingTheSwordOutLooksInTheRememberedSlotThenEverywhere() {
        player.getInventory().setItem(3, sword());
        assertNotNull(ParkedSwords.takeFrom(player.getInventory(), 3, sword()));
        assertNull(player.getInventory().getItem(3));
        player.getInventory().setItem(20, sword());
        assertNotNull(ParkedSwords.takeFrom(player.getInventory(), 3, sword()));
        assertNull(player.getInventory().getItem(20));
        assertNull(ParkedSwords.takeFrom(player.getInventory(), 3, sword()), "no sword left: nothing to park");
    }

    @Test
    void aClickGivesTheSwordBackAndClearsThePark() {
        park(sword());
        assertTrue(parks.returnToInventory(player));
        assertEquals(1, removed.get());
        assertFalse(parks.has(player.getUniqueId()));
        assertEquals(1, count(Material.IRON_SWORD));
        assertFalse(parks.returnToInventory(player), "a second return gives nothing: never duplicated");
        assertEquals(1, count(Material.IRON_SWORD));
    }

    @Test
    void quitWorldChangeAndPluginStopAllUseTheSameReturn() {
        // Quit, world change and plugin stop call returnToInventory: the sword is back exactly once.
        park(sword());
        parks.owners().forEach(id -> parks.returnToInventory(server.getPlayer(id)));
        assertEquals(1, count(Material.IRON_SWORD));
        assertTrue(parks.owners().isEmpty());
    }

    @Test
    void aFullInventoryDoesNotKeepTheSwordInTheInventory() {
        for (int i = 0; i < player.getInventory().getSize(); i++) {
            player.getInventory().setItem(i, new ItemStack(Material.STONE));
        }
        park(sword());
        // It does not fit: the leftover is dropped at the feet (the drop itself is a Bukkit call), never deleted.
        assertTrue(parks.returnToInventory(player));
        assertFalse(parks.has(player.getUniqueId()));
        assertEquals(0, count(Material.IRON_SWORD));
    }

    @Test
    void deathDropsTheSwordWithTheRestOrKeepsItOnKeepInventory() {
        park(sword());
        List<ItemStack> drops = new ArrayList<>();
        assertTrue(parks.returnOnDeath(death(drops)));
        assertEquals(1, drops.size());
        assertFalse(parks.has(player.getUniqueId()));

        park(sword());
        List<ItemStack> noDrops = new ArrayList<>();
        PlayerDeathEvent kept = death(noDrops);
        kept.setKeepInventory(true);
        assertTrue(parks.returnOnDeath(kept));
        assertTrue(noDrops.isEmpty());
        assertEquals(1, count(Material.IRON_SWORD));
    }

    private static final double[] ANGLES = {0, Math.PI / 4, Math.PI / 2, Math.toRadians(200)};

    @Test
    void theRowCoversTheWholeSwordWithNoGap() {
        double length = ParkedSwords.swordLength(3.0);
        double size = 0.6;
        for (double angle : ANGLES) {
            List<ParkedSwords.Spot> row = ParkedSwords.row(angle, length, size);
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            double first = row.get(0).dx() * dx + row.get(0).dz() * dz;
            double last = row.get(row.size() - 1).dx() * dx + row.get(row.size() - 1).dz() * dz;
            // Tip and end of the handle are reached: the end parts reach the ends of the blade.
            assertEquals(-(length - size) / 2.0, first, 1e-9);
            assertEquals((length - size) / 2.0, last, 1e-9);
            for (int i = 1; i < row.size(); i++) {
                double stepX = Math.abs(row.get(i).dx() - row.get(i - 1).dx());
                double stepZ = Math.abs(row.get(i).dz() - row.get(i - 1).dz());
                // Two squares of `size` overlap when their centres are closer than `size` on both axes.
                assertTrue(stepX < size && stepZ < size, "gap at angle " + angle + " part " + i);
                assertTrue(Math.hypot(stepX, stepZ) <= size * ParkedSwords.MAX_STEP + 1e-9);
            }
        }
    }

    @Test
    void theRowScalesWithTheSwordAndNeverHasLessThanOnePart() {
        int small = ParkedSwords.row(0, ParkedSwords.swordLength(1.5), 0.6).size();
        int big = ParkedSwords.row(0, ParkedSwords.swordLength(3.0), 0.6).size();
        assertTrue(big > small);
        assertEquals(1, ParkedSwords.row(0, 0.3, 0.6).size(), "a sword shorter than a part is one part");
    }
}

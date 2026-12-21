package com.alfgoto.rune.gameplay.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.text.Rarity;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Weapon Mastery: kills raise the count of the weapon that made them (docs/jobs/combat-archery.md, Q34). */
class WeaponMasteryTest {

    private PlayerMock player;
    private ServerMock server;
    private ItemRegistry registry;
    private ToolMastery mastery;
    private final Job combat = Job.builder("combat").build();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        server.addSimpleWorld("w");
        player = server.addPlayer();
        Plugin plugin = MockBukkit.createMockPlugin();
        ToolConfig config = ToolConfig.defaults();
        registry = new ItemRegistry(plugin, config);
        mastery = new ToolMastery(plugin, registry, config);
        registry.register(RuneItem.tool("m_sword", Rarity.COMMON, ToolKind.SWORD, "test_rune", ToolSpec.DEFAULT));
        registry.register(RuneItem.tool("m_dagger", Rarity.COMMON, ToolKind.DAGGER, "test_rune", ToolSpec.DEFAULT));
        registry.register(RuneItem.tool("m_bow", Rarity.COMMON, ToolKind.BOW, "test_rune", ToolSpec.DEFAULT));
        registry.register(RuneItem.tool("m_crossbow", Rarity.UNCOMMON, ToolKind.CROSSBOW, "test_rune", ToolSpec.DEFAULT));
        registry.register(RuneItem.tool("m_wand", Rarity.COMMON, ToolKind.WAND, "test_rune", ToolSpec.DEFAULT));
        registry.register(RuneItem.tool("m_axe", Rarity.COMMON, ToolKind.AXE, "test_rune", ToolSpec.DEFAULT));
        server.getPluginManager().registerEvents(new KillMasteryListener(mastery), plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ItemStack create(String id) {
        return registry.create(registry.get(id), 1);
    }

    private ItemStack hold(String id) {
        player.getInventory().setItemInMainHand(create(id));
        return player.getInventory().getItemInMainHand();
    }

    private void kill(ItemStack weapon, double share) {
        Location spot = new Location(player.getWorld(), 0, 64, 0);
        server.getPluginManager()
                .callEvent(JobActionEvent.kill(
                        player, combat, 4 * share, spot, weapon, EntityType.ZOMBIE, share >= 1, share));
    }

    @Test
    void everyWeaponGetsOneCapacityPer300Kills() {
        for (String id : new String[] {"m_sword", "m_dagger", "m_bow", "m_crossbow", "m_wand"}) {
            ItemStack weapon = hold(id);
            MasteryStatus before = mastery.status(weapon).orElseThrow();
            assertEquals(300, before.perCapacity(), id);
            mastery.add(weapon, 299);
            assertEquals(0, mastery.status(weapon).orElseThrow().bonus(), id);
            kill(weapon, 1);
            assertEquals(1, mastery.status(weapon).orElseThrow().bonus(), id);
        }
    }

    @Test
    void farmKillsCountLess() {
        ItemStack sword = hold("m_sword");
        kill(sword, 1);
        kill(sword, 0.25);
        assertEquals(1.25, mastery.progress(player.getInventory().getItemInMainHand()), 1e-9);
    }

    /** An arrow, a Wither wound or a Turret hands a clone: the real weapon in the inventory counts. */
    @Test
    void aSnapshotCountsOnTheWeaponInTheInventory() {
        player.getInventory().setItem(5, create("m_bow"));
        ItemStack snapshot = player.getInventory().getItem(5).clone();
        hold("m_sword");
        kill(snapshot, 1);
        kill(snapshot, 1); // the snapshot is now older than the bow (Mastery count differs)
        assertEquals(2, mastery.progress(player.getInventory().getItem(5)), 1e-9);
        assertEquals(0, mastery.progress(player.getInventory().getItemInMainHand()), 1e-9);
    }

    @Test
    void ofTwoWeaponsWithTheSameIdTheOneWithTheSameDataCounts() {
        ItemStack other = hold("m_sword");
        other.editMeta(meta -> meta.getPersistentDataContainer()
                .set(new org.bukkit.NamespacedKey("rune", "other"), org.bukkit.persistence.PersistentDataType.BYTE, (byte) 1));
        player.getInventory().setItem(5, create("m_sword"));
        ItemStack snapshot = player.getInventory().getItem(5).clone();
        snapshot.editMeta(meta -> ((Damageable) meta).setDamage(3));
        kill(snapshot, 1);
        assertEquals(1, mastery.progress(player.getInventory().getItem(5)), 1e-9);
        assertEquals(0, mastery.progress(player.getInventory().getItemInMainHand()), 1e-9);
    }

    @Test
    void anAxeKeepsItsLogCount() {
        ItemStack axe = hold("m_axe");
        kill(axe, 1);
        assertEquals(0, mastery.progress(player.getInventory().getItemInMainHand()), 1e-9);
        assertEquals(1000, mastery.status(axe).orElseThrow().perCapacity());
    }

    @Test
    void aWeaponThatLeftTheInventoryCountsNowhere() {
        assertFalse(mastery.addKill(player.getInventory(), create("m_sword"), 1));
        hold("m_sword");
        assertTrue(mastery.addKill(player.getInventory(), create("m_sword"), 1));
    }
}

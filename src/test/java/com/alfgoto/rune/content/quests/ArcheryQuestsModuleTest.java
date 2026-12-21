package com.alfgoto.rune.content.quests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class ArcheryQuestsModuleTest {

    private ServerMock server;
    private RunePlugin plugin;
    private WorldMock world;
    private PlayerMock player;
    private QuestTypeRegistry types;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("archery");
        player = server.addPlayer();
        player.teleport(new Location(world, 0, 64, 0));
        types = plugin.context().get(QuestTypeRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private JobActionEvent kill(EntityType mob, double distance, ItemStack weapon, boolean full) {
        return JobActionEvent.kill(
                player, CombatJobsModule.ARCHERY, 4, new Location(world, distance, 64, 0), weapon, mob, full);
    }

    private QuestType type(String id) {
        return types.registry().get(id);
    }

    @Test
    void baseSizesMatchTheDesign() {
        assertEquals(20, type("archery_hunt").baseSize());
        assertEquals(30, type("archery_weapon").baseSize());
        assertEquals(6, type("archery_variety").baseSize());
        assertEquals(10, type("archery_distance").baseSize());
        for (String id : new String[] {"archery_hunt", "archery_weapon", "archery_variety", "archery_distance"}) {
            assertEquals(CombatJobsModule.ARCHERY, type(id).job());
        }
    }

    @Test
    void huntCountsSkeletonsOnly() {
        QuestType hunt = type("archery_hunt");
        assertTrue(hunt.objective().counts(kill(EntityType.SKELETON, 5, null, true)));
        assertTrue(hunt.objective().counts(kill(EntityType.STRAY, 5, null, true)));
        assertFalse(hunt.objective().counts(kill(EntityType.ZOMBIE, 5, null, true)));
        assertFalse(hunt.objective().counts(kill(EntityType.SKELETON, 5, null, false)), "reduced XP");
    }

    @Test
    void weaponCountsTheHuntersBowOnly() {
        QuestType weapon = type("archery_weapon");
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack hunters = items.create(items.get("hunters_bow"), 1);
        ItemStack recurve = items.create(items.get("recurve_bow"), 1);
        assertTrue(weapon.objective().counts(kill(EntityType.ZOMBIE, 5, hunters, true)));
        assertFalse(weapon.objective().counts(kill(EntityType.ZOMBIE, 5, recurve, true)));
        assertFalse(weapon.objective().counts(kill(EntityType.ZOMBIE, 5, null, true)));
        assertFalse(weapon.objective().counts(kill(EntityType.ZOMBIE, 5, hunters, false)), "reduced XP");
    }

    @Test
    void varietyKeysByMobType() {
        QuestType variety = type("archery_variety");
        JobActionEvent zombie = kill(EntityType.ZOMBIE, 5, null, true);
        JobActionEvent creeper = kill(EntityType.CREEPER, 5, null, true);
        assertTrue(variety.objective().counts(zombie));
        assertEquals("ZOMBIE", variety.distinct().apply(zombie));
        assertEquals("CREEPER", variety.distinct().apply(creeper));
        assertFalse(variety.objective().counts(kill(EntityType.ZOMBIE, 5, null, false)), "reduced XP");
    }

    @Test
    void distanceNeedsThirtyBlocks() {
        QuestType distance = type("archery_distance");
        assertTrue(distance.objective().counts(kill(EntityType.ZOMBIE, 30, null, true)));
        assertTrue(distance.objective().counts(kill(EntityType.ZOMBIE, 60, null, true)));
        assertFalse(distance.objective().counts(kill(EntityType.ZOMBIE, 29, null, true)));
        assertFalse(distance.objective().counts(kill(EntityType.ZOMBIE, 60, null, false)), "reduced XP");
    }
}

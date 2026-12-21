package com.alfgoto.rune.content.quests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.quests.QuestAction;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class CombatQuestsModuleTest {

    private RunePlugin plugin;
    private WorldMock world;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        world = server.addSimpleWorld("combat");
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private QuestType type(String id) {
        return plugin.context().get(QuestTypeRegistry.class).registry().get(id);
    }

    private JobActionEvent kill(EntityType mob, ItemStack weapon, boolean fullXp) {
        return JobActionEvent.kill(player, CombatJobsModule.COMBAT, 4, new Location(world, 0, 60, 0), weapon, mob, fullXp);
    }

    @Test
    void theThreeTypesBelongToCombatAndCountKills() {
        int[] sizes = {20, 30, 6};
        String[] ids = {"combat_hunt", "combat_weapon", "combat_variety"};
        for (int i = 0; i < ids.length; i++) {
            assertEquals(CombatJobsModule.COMBAT, type(ids[i]).job());
            assertEquals(sizes[i], type(ids[i]).baseSize());
            assertEquals(QuestAction.KILL, type(ids[i]).action());
        }
        assertEquals(12, type("combat_variety").maxSize());
    }

    @Test
    void huntCountsFullZombieKillsOnly() {
        var hunt = type("combat_hunt").objective();
        assertTrue(hunt.counts(kill(EntityType.ZOMBIE, null, true)));
        assertFalse(hunt.counts(kill(EntityType.SKELETON, null, true)));
        assertFalse(hunt.counts(kill(EntityType.ZOMBIE, null, false)));
    }

    @Test
    void weaponCountsFullKillsWithTheFlintSwordOnly() {
        var weapon = type("combat_weapon").objective();
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack flint = items.create(items.get("flint_sword"), 1);
        assertTrue(weapon.counts(kill(EntityType.ZOMBIE, flint, true)));
        assertTrue(weapon.counts(kill(EntityType.COW, flint, true)));
        assertFalse(weapon.counts(kill(EntityType.ZOMBIE, flint, false)));
        assertFalse(weapon.counts(kill(EntityType.ZOMBIE, new ItemStack(Material.WOODEN_SWORD), true)));
        assertFalse(weapon.counts(kill(EntityType.ZOMBIE, null, true)));
    }

    @Test
    void varietyKeysDifferPerMobAndSkipReducedKills() {
        var variety = type("combat_variety");
        assertTrue(variety.objective().counts(kill(EntityType.CREEPER, null, true)));
        assertFalse(variety.objective().counts(kill(EntityType.CREEPER, null, false)));
        assertNotEquals(
                variety.distinct().apply(kill(EntityType.CREEPER, null, true)),
                variety.distinct().apply(kill(EntityType.SPIDER, null, true)));
        assertEquals(
                variety.distinct().apply(kill(EntityType.CREEPER, null, true)),
                variety.distinct().apply(kill(EntityType.CREEPER, null, true)));
    }

    @Test
    void aBlockActionIsNotAKill() {
        assertFalse(CombatQuestsModule.isFullKill(new JobActionEvent(player, CombatJobsModule.COMBAT)));
    }
}

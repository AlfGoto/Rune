package com.alfgoto.rune.content.bearers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.Test;

/** Blade Orbit on a Rune Bearer: swords by Rank, zombie family only. */
class BladeOrbitBearerTest {

    private BladeOrbitBearer.Settings settings() {
        return BladeOrbitBearerModule.settings(YamlConfiguration.loadConfiguration(new InputStreamReader(
                getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)));
    }

    @Test
    void rankOneTwoThreeCarryTwoThreeFourSwords() {
        var ability = new BladeOrbitBearer(settings(), null);
        assertEquals(2, ability.swords(1));
        assertEquals(3, ability.swords(2));
        assertEquals(4, ability.swords(3));
    }

    @Test
    void swordsHurtPlayersOnlyAndGoWithTheMob() {
        var server = org.mockbukkit.mockbukkit.MockBukkit.mock();
        try {
            var world = server.addSimpleWorld("far");
            var at = new org.bukkit.Location(world, 0, 64, 0);
            var mob = (org.bukkit.entity.Mob) world.spawnEntity(at, EntityType.ZOMBIE);
            var cow = world.spawnEntity(at, EntityType.COW);
            var other = (org.bukkit.entity.LivingEntity) world.spawnEntity(at, EntityType.ZOMBIE);
            var player = server.addPlayer("victim");
            player.setLocation(at);
            player.setGameMode(org.bukkit.GameMode.SURVIVAL);
            double cowHealth = ((org.bukkit.entity.LivingEntity) cow).getHealth();
            double otherHealth = other.getHealth();
            var orbits = new com.alfgoto.rune.gameplay.weapons.BladeOrbits(
                    null, new com.alfgoto.rune.gameplay.weapons.BladeOrbits.Settings(1.0, 1.0, 90.0, 1.5, 10, 1f));
            var ability = new BladeOrbitBearer(settings(), orbits);
            double before = player.getHealth();
            for (int i = 0; i < 10; i++) {
                ability.act(mob, 1);
            }
            assertTrue(player.getHealth() < before);
            assertEquals(cowHealth, ((org.bukkit.entity.LivingEntity) cow).getHealth());
            assertEquals(otherHealth, other.getHealth());
            long displays = world.getEntitiesByClass(org.bukkit.entity.ItemDisplay.class).size();
            assertEquals(2, displays);
            ability.onRemoved(mob);
            assertEquals(0, world.getEntitiesByClass(org.bukkit.entity.ItemDisplay.class).size());
        } finally {
            org.mockbukkit.mockbukkit.MockBukkit.unmock();
        }
    }

    @Test
    void numbersAreInItsOwnConfig() {
        var settings = settings();
        assertTrue(settings.damage() > 0);
        assertEquals(Material.IRON_SWORD, settings.sword());
        assertFalse(EntityType.SKELETON.getEntityClass().isAssignableFrom(org.bukkit.entity.Zombie.class));
    }
}

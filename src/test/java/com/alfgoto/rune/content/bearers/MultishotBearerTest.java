package com.alfgoto.rune.content.bearers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Mob;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Multishot on a Rune Bearer: who carries it and how many arrows fly. */
class MultishotBearerTest {

    private ServerMock server;
    private WorldMock world;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("far");
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Mob skeleton(EntityType type, Material hand) {
        Mob mob = (Mob) world.spawnEntity(new Location(world, 0, 64, 0), type);
        mob.getEquipment().setItemInMainHand(new ItemStack(hand));
        return mob;
    }

    @Test
    void onlySkeletonsWithABowCarryIt() {
        MultishotBearer ability = new MultishotBearer();
        assertTrue(ability.canCarry(skeleton(EntityType.SKELETON, Material.BOW)));
        assertTrue(ability.canCarry(skeleton(EntityType.STRAY, Material.BOW)));
        assertFalse(ability.canCarry(skeleton(EntityType.SKELETON, Material.AIR)));
        assertFalse(ability.canCarry(skeleton(EntityType.ZOMBIE, Material.BOW)));
    }
}

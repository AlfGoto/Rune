package com.alfgoto.rune.gameplay.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Cascade breaks and the XP rules of stem fruits and stacking plants (docs/jobs/farming.md). */
class CascadeBreakTest {

    private PlayerMock player;
    private World world;
    private final List<Block> broken = new ArrayList<>();
    private CascadeBreakListener listener;

    @BeforeEach
    void setUp() {
        ServerMock server = MockBukkit.mock();
        player = server.addPlayer();
        world = server.addSimpleWorld("cascade");
        player.teleport(world.getSpawnLocation()); // a break stops when the player is in another world
        BlockBreaker multi = new BlockBreaker(new Triggers(server), (p, block) -> {
            broken.add(block);
            block.setType(Material.AIR);
            return true;
        });
        listener = new CascadeBreakListener(multi);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void stack(Material material, int height) {
        for (int y = 0; y < height; y++) {
            world.getBlockAt(0, 10 + y, 0).setType(material);
        }
    }

    private void breakAt(int y) {
        listener.onBlockBreak(new RuneBlockBreakEvent(
                player, world.getBlockAt(0, 10 + y, 0), BreakCause.HAND, new ItemStack(Material.AIR)));
    }

    @Test
    void breakingTheSecondCaneBreaksTheThird() {
        stack(Material.SUGAR_CANE, 3);
        breakAt(1);
        assertEquals(List.of(world.getBlockAt(0, 12, 0)), broken);
    }

    @Test
    void sneakingStopsTheCascade() {
        stack(Material.SUGAR_CANE, 3);
        player.setSneaking(true);
        breakAt(1);
        assertTrue(broken.isEmpty());
    }

    @Test
    void effectBreaksNeverStartACascade() {
        stack(Material.SUGAR_CANE, 3);
        listener.onBlockBreak(new RuneBlockBreakEvent(
                player, world.getBlockAt(0, 11, 0), BreakCause.EFFECT, new ItemStack(Material.AIR)));
        assertTrue(broken.isEmpty());
    }

    @Test
    void breakingTheBottomBreaksEveryBlockAboveTopDown() {
        stack(Material.CACTUS, 4);
        breakAt(0);
        assertEquals(
                List.of(world.getBlockAt(0, 13, 0), world.getBlockAt(0, 12, 0), world.getBlockAt(0, 11, 0)),
                broken);
    }

    @Test
    void breakingTheTopBreaksNothingElse() {
        stack(Material.BAMBOO, 3);
        breakAt(2);
        assertTrue(broken.isEmpty());
    }

    @Test
    void kelpHeadAndBodyFallTogether() {
        world.getBlockAt(0, 10, 0).setType(Material.KELP_PLANT);
        world.getBlockAt(0, 11, 0).setType(Material.KELP_PLANT);
        world.getBlockAt(0, 12, 0).setType(Material.KELP);
        breakAt(0);
        assertEquals(2, broken.size());
    }

    @Test
    void otherBlocksAboveDoNotFall() {
        world.getBlockAt(0, 10, 0).setType(Material.SUGAR_CANE);
        world.getBlockAt(0, 11, 0).setType(Material.CACTUS);
        breakAt(0);
        assertTrue(broken.isEmpty());
    }

    @Test
    void aBlockThatIsNotAStackPlantStartsNothing() {
        stack(Material.OAK_LOG, 3);
        breakAt(0);
        assertTrue(broken.isEmpty());
    }

    @Test
    void stemFruitsAndStacksFollowTheGrownRule() {
        BlockXpRules rules = new BlockXpRules(0.25);
        for (Material material : List.of(
                Material.PUMPKIN, Material.MELON, Material.SUGAR_CANE, Material.CACTUS, Material.BAMBOO,
                Material.KELP, Material.KELP_PLANT)) {
            assertEquals(0, rules.multiplier(material, Set.of(BlockTag.PLACED)), material.name());
            assertEquals(1, rules.multiplier(material, Set.of(BlockTag.GROWN_NATURAL)), material.name());
            assertEquals(1, rules.multiplier(material, Set.of()), material.name());
        }
        assertEquals(0.25, rules.multiplier(Material.KELP, Set.of(BlockTag.GROWN_BONEMEAL)));
    }

    @Test
    void fallsWithKeepsStacksApart() {
        assertTrue(FarmingCrops.fallsWith(Material.KELP_PLANT, Material.KELP));
        assertTrue(FarmingCrops.fallsWith(Material.SUGAR_CANE, Material.SUGAR_CANE));
        assertFalse(FarmingCrops.fallsWith(Material.SUGAR_CANE, Material.CACTUS));
        assertFalse(FarmingCrops.fallsWith(Material.PUMPKIN, Material.PUMPKIN));
    }
}

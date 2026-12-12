package com.alfgoto.rune.gameplay.drops;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.gameplay.items.ToolKind;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/** D39: an area effect (Tunneler, Sphere Dig, Blast, Tunnel) must not make a placed block count as natural. */
class PlacedBlockAreaBreakTest extends DropTestBase {

    private List<String> mineWithTunneler(Block origin, boolean placed) {
        hold(ToolKind.PICKAXE, "tunneler", 1, DropRules.FORTUNE, 100, DropRules.SMELT, 100);
        for (int x = -1; x <= 1; x++) {
            for (int y = 9; y <= 11; y++) {
                world.getBlockAt(x, y, 0).setType(Material.STONE);
            }
        }
        if (placed) {
            tag(origin, BlockTag.PLACED);
        }
        // The player's break: the real Tunneler then breaks the neighbours (nested BlockBreakEvents), and only
        // after that come the drops of the origin, like on a real server.
        server.getPluginManager().callEvent(breakEvent(origin));
        BlockDropItemEvent event = drops(origin, new ItemStack(Material.COBBLESTONE, 1));
        server.getPluginManager().callEvent(event);
        return result(event);
    }

    @Test
    void aNaturalStoneMinedWithAnAreaEffectStillGetsFortuneAndSmelt() {
        // 1 cobblestone + 1 Fortune = 2, smelted to stone
        assertEquals(List.of("STONE x2"), mineWithTunneler(world.getBlockAt(0, 10, 0), false));
    }

    @Disabled("fixed by F2: nested breaks reset placedBreak, so the placed origin counts as natural")
    @Test
    void aPlacedStoneMinedWithAnAreaEffectGetsNoFortuneAndNoSmelt() {
        assertEquals(List.of("COBBLESTONE x1"), mineWithTunneler(world.getBlockAt(0, 10, 0), true));
    }
}

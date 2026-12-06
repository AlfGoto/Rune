package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.woodcutting.ReplantRules;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Replant on a hoe (docs/jobs/farming.md): harvesting a mature age crop (wheat, carrots, potatoes, beetroots, nether
 * wart, cocoa) with a Rune Tool that has the Rune puts the same crop back at age 0. It is free: no seed is taken. It
 * is skipped where the crop could not stand. Stack plants (cane, cactus, bamboo, kelp) and stems have nothing to
 * replant: their base stays. The crop is set one tick later, after the break has finished. Planting does not fire a
 * block place event, so the new crop is not a player-placed block.
 */
final class CropReplantListener implements Listener {

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final CustomBlocks customBlocks;

    CropReplantListener(Plugin plugin, ItemRegistry items, ToolLoadout loadout, CustomBlocks customBlocks) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
        this.customBlocks = customBlocks;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBlockBreak(RuneBlockBreakEvent event) {
        Block block = event.block();
        Material type = block.getType();
        // Berry bushes are harvested by right-click and are not broken: they are not replanted here.
        if (!FarmingCrops.AGE_CROPS.contains(type) || type == Material.SWEET_BERRY_BUSH) {
            return;
        }
        // A Custom Block crop (golden carrot) is never replanted as the plain vanilla crop (ADR 0006).
        if (customBlocks.at(block).isPresent()) {
            return;
        }
        if (!(block.getBlockData() instanceof Ageable ageable) || ageable.getAge() < ageable.getMaximumAge()) {
            return;
        }
        ItemStack tool = event.item();
        if (items.of(tool).isEmpty() || Stacking.total(ReplantRules.REPLANT, loadout.sources(tool)) < 1) {
            return;
        }
        // Same data (cocoa keeps its facing), back to age 0.
        Ageable young = (Ageable) ageable.clone();
        young.setAge(0);
        plugin.getServer().getScheduler().runTask(plugin, () -> plant(block, young));
    }

    private static void plant(Block block, BlockData young) {
        if (!block.getType().isAir() || !young.isSupported(block)) {
            return;
        }
        block.setBlockData(young);
    }
}

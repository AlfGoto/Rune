package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.foundations.triggers.TreeFelled;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Motherroot: a tree felled with the Relic regrows at once where it stood. A sapling is planted and bone-meal
 * growth is applied until it becomes a tree, so the new tree counts as grown by bone meal (x0.25 XP, see
 * docs/jobs/woodcutting.md). It runs one tick later because the last log is still in the world while
 * {@link TreeFelled} runs. Where the sapling cannot stand, nothing happens.
 */
final class RegrowListener implements Listener {

    /** Bone meal tries per sapling: a sapling needs a few, and a blocked one must not loop forever. */
    private static final int MAX_TRIES = 40;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects active;

    RegrowListener(Plugin plugin, ItemRegistry items, ActiveEffects active) {
        this.plugin = plugin;
        this.items = items;
        this.active = active;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTreeFelled(TreeFelled event) {
        ItemStack tool = event.item();
        if (items.of(tool).isEmpty() || Stacking.total(RelicTraits.REGROW, active.tool(event.player())) < 1) {
            return;
        }
        List<Block> bases = event.bases();
        Optional<Material> sapling = ReplantRules.saplingFor(event.lastLog().getType());
        if (bases.isEmpty() || sapling.isEmpty()) {
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> regrow(bases, sapling.get()));
    }

    private static void regrow(List<Block> bases, Material sapling) {
        List<Block> planted = new ArrayList<>();
        for (Block base : bases) {
            if (plant(base, sapling)) {
                planted.add(base);
            }
        }
        // Bone meal never grows a 2x2 tree from fewer than four saplings: undo a partial planting.
        if (bases.size() == 4 && planted.size() < 4) {
            planted.forEach(base -> base.setType(Material.AIR));
            return;
        }
        // A 2x2 tree needs all four saplings in place before the first one grows.
        for (Block base : planted) {
            for (int i = 0; i < MAX_TRIES && base.getType() == sapling; i++) {
                base.applyBoneMeal(BlockFace.UP);
            }
        }
    }

    private static boolean plant(Block base, Material sapling) {
        if (!base.getType().isAir() && !base.isReplaceable()) {
            return false;
        }
        var data = sapling.createBlockData();
        if (!data.isSupported(base)) {
            return false;
        }
        base.setBlockData(data);
        return true;
    }
}

package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.woodcutting.ReplantRules;
import java.util.Map;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Replant on a hoe (docs/jobs/farming.md): harvesting a mature age crop (wheat, carrots, potatoes, beetroots, nether
 * wart, cocoa) with a Rune Tool that has the Rune puts the same crop back at age 0. It uses one seed from the
 * player's inventory (wheat seeds, carrot, potato, beetroot seeds, nether wart, cocoa beans); with none, nothing is
 * replanted. Creative players pay nothing. It is skipped where the crop could not stand. Stack plants (cane, cactus, bamboo, kelp) and stems have nothing to
 * replant: their base stays. The crop is set one tick later, after the break has finished. Planting does not fire a
 * block place event, so the new crop is not a player-placed block.
 */
final class CropReplantListener implements Listener {

    /** The item that replants each crop. */
    private static final Map<Material, Material> SEEDS = Map.of(
            Material.WHEAT, Material.WHEAT_SEEDS,
            Material.CARROTS, Material.CARROT,
            Material.POTATOES, Material.POTATO,
            Material.BEETROOTS, Material.BEETROOT_SEEDS,
            Material.NETHER_WART, Material.NETHER_WART,
            Material.COCOA, Material.COCOA_BEANS);

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects active;
    private final CustomBlocks customBlocks;

    CropReplantListener(Plugin plugin, ItemRegistry items, ActiveEffects active, CustomBlocks customBlocks) {
        this.plugin = plugin;
        this.items = items;
        this.active = active;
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
        if (items.of(tool).isEmpty() || Stacking.total(ReplantRules.REPLANT, active.tool(event.player())) < 1) {
            return;
        }
        // Same data (cocoa keeps its facing), back to age 0.
        Ageable young = (Ageable) ageable.clone();
        young.setAge(0);
        Material seed = SEEDS.get(type);
        if (seed == null) {
            return;
        }
        Player player = event.player();
        plugin.getServer().getScheduler().runTask(plugin, () -> plant(player, block, young, seed));
    }

    private static void plant(Player player, Block block, BlockData young, Material seed) {
        if (!block.getType().isAir() || !young.isSupported(block)) {
            return;
        }
        // The seed is taken only when the crop is really planted; no seed in the inventory, no replant.
        if (player.getGameMode() != GameMode.CREATIVE
                && !player.getInventory().removeItem(new ItemStack(seed, 1)).isEmpty()) {
            return;
        }
        block.setBlockData(young);
    }
}

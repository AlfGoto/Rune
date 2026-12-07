package com.alfgoto.rune.gameplay.excavation;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Frost Shovel: while an unbroken tool with the {@link #FROST_WALKER} Trait is in the main hand, still water
 * within a small radius under the player's feet turns into frosted ice (it melts on its own, like the vanilla
 * Frost Walker enchantment). The binding value is the radius.
 */
public final class FrostWalkerListener implements Listener {

    /** The effect id of the Frost Walker Trait binding. The binding value is the radius in blocks. */
    public static final String FROST_WALKER = "frost_walker";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Predicate<ItemStack> isBroken;

    public FrostWalkerListener(ItemRegistry items, ToolLoadout loadout, Predicate<ItemStack> isBroken) {
        this.items = items;
        this.loadout = loadout;
        this.isBroken = isBroken;
    }

    /** The Frost Walker radius for the tool in the main hand (0 = none). */
    int radius(Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (tool == null || items.of(tool).isEmpty() || isBroken.test(tool)) {
            return 0;
        }
        return (int) Math.floor(loadout.total(tool, FROST_WALKER));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to == null || event.getFrom().getBlock().equals(to.getBlock())) {
            return;
        }
        Player player = event.getPlayer();
        if (player.isFlying() || player.isSneaking()) {
            return;
        }
        int radius = radius(player);
        if (radius <= 0) {
            return;
        }
        Block center = to.getBlock().getRelative(0, -1, 0);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius + 1) {
                    continue;
                }
                freeze(center.getRelative(dx, 0, dz));
            }
        }
    }

    private static void freeze(Block block) {
        if (block.getType() != Material.WATER
                || !(block.getBlockData() instanceof Levelled water)
                || water.getLevel() != 0
                || !block.getRelative(0, 1, 0).getType().isAir()) {
            return;
        }
        BlockData ice = Material.FROSTED_ICE.createBlockData();
        if (ice instanceof Ageable age) {
            age.setAge(0);
        }
        block.setBlockData(ice, false);
    }
}

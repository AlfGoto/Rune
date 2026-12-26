package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.gameplay.drops.DropOwner;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.woodcutting.LeafRules.Offset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Leaf Fall and Orchard, for a player who breaks a block with a Rune Tool.
 *
 * <ul>
 *   <li>Leaf Fall: breaking a log makes the leaves around it fall at once, with their normal drops. They are
 *       broken without a break event, so they give 0 XP.
 *   <li>Orchard: each leaf the player breaks, or makes fall, can roll its vanilla loot again and keep only the
 *       apples and saplings.
 * </ul>
 */
final class LeafListener implements Listener {

    private final ItemRegistry items;
    private final ActiveEffects active;
    private final DoubleSupplier random;
    private final BlockTracker tracker;
    private Block placedLog;

    LeafListener(ItemRegistry items, ActiveEffects active, BlockTracker tracker, DoubleSupplier random) {
        this.items = items;
        this.active = active;
        this.tracker = tracker;
        this.random = random;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (items.of(tool).isEmpty()) {
            return;
        }
        List<Stacking.Source> sources = active.tool(player);
        Block block = event.getBlock();
        if (Tag.LEAVES.isTagged(block.getType())) {
            // Leaves a player placed give no bonus, same as for Leaf Fall.
            if (block.getBlockData() instanceof Leaves data && !data.isPersistent()) {
                leafDrops(random, player, tool, sources, block);
            }
        } else if (Tag.LOGS.isTagged(block.getType())) {
            // A log a player placed does not make leaves fall: no free golden apples under a natural canopy.
            if (!block.equals(placedLog)) {
                leafFall(player, tool, sources, block);
            }
        }
        placedLog = null;
    }

    /** The block tracker clears its tags at MONITOR, so the PLACED tag is read before that, same as the drop listeners. */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void rememberPlaced(BlockBreakEvent event) {
        placedLog = tracker.has(event.getBlock(), BlockTag.PLACED) ? event.getBlock() : null;
    }

    private void leafFall(Player player, ItemStack tool, List<Stacking.Source> sources, Block log) {
        double radius = Stacking.total(LeafRules.LEAF_FALL, sources);
        if (radius < 1) {
            return;
        }
        List<Block> falling = new ArrayList<>();
        for (Offset offset : LeafRules.offsets(radius)) {
            Block leaves = log.getRelative(offset.x(), offset.y(), offset.z());
            // Leaves a player placed do not decay in vanilla, so they do not fall either.
            if (leaves.getBlockData() instanceof Leaves data && !data.isPersistent()) {
                falling.add(leaves);
            }
        }
        if (falling.isEmpty()) {
            return;
        }
        // One burst per log, fired before the leaves go.
        EffectUsedEvent.fire(player, LeafRules.LEAF_FALL, log.getLocation().add(0.5, 0.5, 0.5), falling, radius);
        for (Block leaves : falling) {
            leafDrops(random, player, tool, sources, leaves);
            DropOwner.claim(player, leaves::breakNaturally);
        }
    }

    /** Rolls the vanilla loot again for each Orchard roll (apples and saplings only), then the Golden Bough rolls. */
    static void leafDrops(
            DoubleSupplier random, Player player, ItemStack tool, List<Stacking.Source> sources, Block leaves) {
        int rolls = Stacking.rolls(Stacking.total(LeafRules.ORCHARD, sources), random);
        for (int i = 0; i < rolls; i++) {
            for (ItemStack drop : leaves.getDrops(tool, player)) {
                if (isOrchardDrop(drop.getType())) {
                    DropOwner.drop(player, leaves.getLocation().add(0.5, 0.5, 0.5), drop);
                }
            }
        }
        // Golden Bough: oak leaves can also give a golden apple, very rarely an enchanted one.
        if (leaves.getType() == Material.OAK_LEAVES) {
            dropRolled(random, player, leaves, sources, LeafRules.GOLDEN_APPLE, Material.GOLDEN_APPLE);
            dropRolled(
                    random, player, leaves, sources, LeafRules.ENCHANTED_GOLDEN_APPLE, Material.ENCHANTED_GOLDEN_APPLE);
        }
    }

    private static void dropRolled(
            DoubleSupplier random,
            Player player,
            Block leaves,
            List<Stacking.Source> sources,
            String effect,
            Material item) {
        int count = Stacking.rolls(Stacking.total(effect, sources), random);
        for (int i = 0; i < count; i++) {
            DropOwner.drop(player, leaves.getLocation().add(0.5, 0.5, 0.5), new ItemStack(item));
        }
    }

    static boolean isOrchardDrop(Material type) {
        return type == Material.APPLE || Tag.SAPLINGS.isTagged(type);
    }
}

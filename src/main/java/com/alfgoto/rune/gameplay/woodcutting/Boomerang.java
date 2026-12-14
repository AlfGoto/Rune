package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

/** Boomerang: the axe flies along the player's look, breaks the first block it meets (axe, pickaxe or shovel), and comes back. */
public final class Boomerang {

    /** Effect id of Boomerang: the range in blocks. */
    public static final String BOOMERANG = "boomerang";

    private static final double STEP = 0.5;
    /** Blocks the flying axe travels each tick. */
    private static final double SPEED = 1.5;
    /** The axe is caught when it is this close to the player. */
    private static final double CATCH_DISTANCE = 1.5;
    private static final float SPIN_DEGREES = 50f;

    private Boomerang() {}

    /**
     * The first block on the player's look line within {@code range} blocks, if the thrown tool breaks it: it must be
     * natural (not tagged {@link BlockTag#PLACED}) and {@code harvestable} (the tool's Harvest Tier). The tool flies
     * through air and (axe only) leaves, and stops on any other solid block: a placed block or one the tool cannot
     * harvest stops it, so nothing breaks.
     */
    public static Optional<Block> firstBlock(
            Player player, double range, BlockTracker tracker, boolean flyThroughLeaves, Predicate<Block> harvestable) {
        Location eye = player.getEyeLocation();
        Vector direction = eye.getDirection().normalize();
        for (double distance = STEP; distance <= range; distance += STEP) {
            Block block = eye.clone().add(direction.clone().multiply(distance)).getBlock();
            if (block.isPassable()) {
                continue;
            }
            if (flyThroughLeaves && Tag.LEAVES.isTagged(block.getType())) {
                continue;
            }
            if (!tracker.has(block, BlockTag.PLACED) && harvestable.test(block)) {
                return Optional.of(block);
            }
            return Optional.empty();
        }
        return Optional.empty();
    }

    /**
     * Shows the axe flying to {@code target} and back to the player. Display only: the block is broken elsewhere.
     * {@code onDone} runs once, when the axe is back (or the flight is cut short).
     */
    public static void fly(Plugin plugin, Player player, ItemStack axe, Block target, Runnable onDone) {
        Location start = player.getEyeLocation().subtract(0, 0.3, 0);
        ItemStack shown = axe.clone();
        shown.setAmount(1);
        ItemDisplay display = (ItemDisplay) player.getWorld().spawnEntity(start, EntityType.ITEM_DISPLAY);
        display.setItemStack(shown);
        display.setBillboard(Display.Billboard.FIXED);
        display.setTeleportDuration(1);
        Location goal = target.getLocation().add(0.5, 0.5, 0.5);
        player.getWorld().playSound(start, Sound.ITEM_TRIDENT_THROW, 1f, 1f);
        new BukkitRunnable() {
            private boolean returning;
            private int ticks;

            @Override
            public void run() {
                ticks++;
                if (!display.isValid() || !player.isOnline() || ticks > 200) {
                    display.remove();
                    cancel();
                    onDone.run();
                    return;
                }
                Location at = display.getLocation();
                Location aim = returning ? player.getEyeLocation().subtract(0, 0.3, 0) : goal;
                Vector to = aim.toVector().subtract(at.toVector());
                double left = to.length();
                if (left <= (returning ? CATCH_DISTANCE : SPEED)) {
                    if (returning) {
                        player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1f, 1f);
                        display.remove();
                        cancel();
                        onDone.run();
                        return;
                    }
                    returning = true;
                    return;
                }
                Location next = at.add(to.normalize().multiply(SPEED));
                next.setYaw(next.getYaw() + SPIN_DEGREES);
                display.teleport(next);
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }
}

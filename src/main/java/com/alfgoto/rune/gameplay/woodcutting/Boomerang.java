package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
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
    /** A mob this close to the flying weapon is hit. */
    private static final double HIT_RADIUS = 1.2;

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

    /** True for a tool thrown at blocks (axe, pickaxe, shovel); any other weapon is thrown at mobs. */
    public static boolean isBlockTool(ItemStack tool) {
        return Tag.ITEMS_AXES.isTagged(tool.getType())
                || Tag.ITEMS_PICKAXES.isTagged(tool.getType())
                || Tag.ITEMS_SHOVELS.isTagged(tool.getType());
    }

    /**
     * Throws a sword-like weapon along the look (Q17). The trip out ends at the first mob (hit as the player would
     * hit it, so the weapon's effects and the damage pipeline apply); on the way back every mob it passes is hit.
     * {@code onDone} runs once, when the weapon is back (or the flight is cut short).
     */
    public static void flyAtMobs(Plugin plugin, Player player, ItemStack weapon, double range, Runnable onDone) {
        Location start = player.getEyeLocation().subtract(0, 0.3, 0);
        ItemDisplay display = spawnDisplay(player, weapon, start);
        BoomerangFlight<LivingEntity> flight = new BoomerangFlight<>(
                start.toVector(), player.getEyeLocation().getDirection(), range, SPEED, CATCH_DISTANCE);
        new BukkitRunnable() {
            private int ticks;

            @Override
            public void run() {
                ticks++;
                if (!display.isValid() || !player.isOnline() || ticks > 200) {
                    finish();
                    return;
                }
                var step = flight.step(
                        player.getEyeLocation().subtract(0, 0.3, 0).toVector(),
                        point -> mobsNear(player, point.toLocation(player.getWorld())),
                        point -> !point.toLocation(player.getWorld()).getBlock().isPassable());
                Location next = step.position().toLocation(player.getWorld());
                next.setYaw(display.getLocation().getYaw() + SPIN_DEGREES);
                display.teleport(next);
                for (LivingEntity mob : step.hits()) {
                    if (mob.isValid()) {
                        // Not player.attack: it scales by the melee charge, so the 2nd mob of a tick would be weak.
                        // damage(amount, player) still fires the ENTITY_ATTACK event the damage pipeline listens to.
                        var attack = player.getAttribute(Attribute.ATTACK_DAMAGE);
                        mob.damage(attack == null ? 1.0 : attack.getValue(), player);
                    }
                }
                if (step.done()) {
                    player.getWorld().playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1f, 1f);
                    finish();
                }
            }

            private void finish() {
                display.remove();
                cancel();
                onDone.run();
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    /** Spawns the flying item and plays the throw sound. */
    private static ItemDisplay spawnDisplay(Player player, ItemStack tool, Location start) {
        ItemStack shown = tool.clone();
        shown.setAmount(1);
        ItemDisplay display = (ItemDisplay) player.getWorld().spawnEntity(start, EntityType.ITEM_DISPLAY);
        display.setItemStack(shown);
        display.setBillboard(Display.Billboard.FIXED);
        display.setTeleportDuration(1);
        player.getWorld().playSound(start, Sound.ITEM_TRIDENT_THROW, 1f, 1f);
        return display;
    }

    /** Mobs around a point; the thrower's own tamed animals are skipped. */
    private static Set<LivingEntity> mobsNear(Player player, Location point) {
        Set<LivingEntity> mobs = new HashSet<>();
        for (LivingEntity entity : point.getNearbyLivingEntities(HIT_RADIUS)) {
            if (!(entity instanceof Player) && !(entity instanceof ArmorStand) && !entity.isDead()
                    && !IgnoredMobs.isIgnored(entity)
                    && !(entity instanceof org.bukkit.entity.Tameable pet && player.equals(pet.getOwner()))) {
                mobs.add(entity);
            }
        }
        return mobs;
    }

    /**
     * Shows the axe flying to {@code target} and back to the player. Display only: the block is broken elsewhere.
     * {@code onDone} runs once, when the axe is back (or the flight is cut short).
     */
    public static void fly(Plugin plugin, Player player, ItemStack axe, Block target, Runnable onDone) {
        Location start = player.getEyeLocation().subtract(0, 0.3, 0);
        ItemDisplay display = spawnDisplay(player, axe, start);
        Location goal = target.getLocation().add(0.5, 0.5, 0.5);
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

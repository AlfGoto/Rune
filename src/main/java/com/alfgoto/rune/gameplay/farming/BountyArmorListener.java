package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.DoubleSupplier;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDispenseArmorEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemBreakEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Applies the Bounty armor Traits of the worn pieces (their values already follow the charges): the chance of one
 * extra drop on a harvested crop (on drops), damage and fall damage reduction (on damage), and movement speed and
 * jump strength (modifiers refreshed when charges or armor change).
 */
final class BountyArmorListener implements Listener {

    private final Plugin plugin;
    private final ToolLoadout loadout;
    private final BlockTracker tracker;
    private final DoubleSupplier random;
    private final NamespacedKey moveKey;
    private final NamespacedKey jumpKey;

    /** The block just broken, if it was tagged {@code placed}. The drop event follows the break event at once. */
    private Block placedBreak;

    /** The block just broken, if it was tagged {@code grown-bonemeal}. */
    private Block bonemealBreak;

    BountyArmorListener(Plugin plugin, ToolLoadout loadout, BlockTracker tracker, DoubleSupplier random) {
        this.plugin = plugin;
        this.loadout = loadout;
        this.tracker = tracker;
        this.random = random;
        this.moveKey = new NamespacedKey(plugin, "bounty_move_speed");
        this.jumpKey = new NamespacedKey(plugin, "bounty_jump");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        // Read the tag here: Block Tracking clears it at MONITOR, before the drop event.
        placedBreak = tracker.has(event.getBlock(), BlockTag.PLACED) ? event.getBlock() : null;
        bonemealBreak = tracker.has(event.getBlock(), BlockTag.GROWN_BONEMEAL) ? event.getBlock() : null;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        boolean placed = placedBreak != null && placedBreak.equals(event.getBlock());
        placedBreak = null;
        boolean bonemeal = bonemealBreak != null && bonemealBreak.equals(event.getBlock());
        bonemealBreak = null;
        // A bone-meal crop gives no extra drop, like it gives no charge.
        if (bonemeal || !isNaturalHarvest(event, placed)) {
            return;
        }
        double chance = loadout.wornTotal(event.getPlayer(), BountyRules.EXTRA_DROP);
        if (!extra(chance, random.getAsDouble())) {
            return;
        }
        // One extra of the crop's main drop (the first stack).
        if (!event.getItems().isEmpty()) {
            Item item = event.getItems().get(0);
            ItemStack stack = item.getItemStack();
            stack.setAmount(stack.getAmount() + 1);
            item.setItemStack(stack);
        }
    }

    /** A grown crop: a mature age crop, or a fruit a stem grew (a placed fruit gives nothing). */
    private static boolean isNaturalHarvest(BlockDropItemEvent event, boolean placed) {
        var type = event.getBlockState().getType();
        if (FarmingCrops.AGE_CROPS.contains(type)) {
            return event.getBlockState().getBlockData() instanceof Ageable crop
                    && crop.getAge() >= crop.getMaximumAge();
        }
        return !placed && FarmingCrops.STEM_FRUITS.contains(type);
    }

    /** True when the roll (0 to 1) is under the chance in percent. */
    static boolean extra(double percent, double roll) {
        return percent > 0 && roll < percent / 100.0;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        double factor = 1 - fraction(loadout.wornTotal(player, BountyRules.DAMAGE_REDUCTION));
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            factor *= 1 - fraction(loadout.wornTotal(player, BountyRules.FALL_REDUCTION));
        }
        if (factor < 1) {
            event.setDamage(event.getDamage() * factor);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onBountyChange(BountyChangeEvent event) {
        refresh(event.player());
    }

    // Armor changes through the inventory (click, drag) or a right-click equip.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            later(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDrag(InventoryDragEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            later(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction().isRightClick()) {
            later(event.getPlayer());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onItemBreak(PlayerItemBreakEvent event) {
        later(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDispenseArmor(BlockDispenseArmorEvent event) {
        if (event.getTargetEntity() instanceof Player player) {
            later(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        later(event.getPlayer());
    }

    // Refresh one tick later, once the armor or the player is in its new state.
    private void later(Player player) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                refresh(player);
            }
        });
    }

    /** Sets the movement speed and jump strength modifiers from the worn pieces and the charges now. */
    void refresh(Player player) {
        AttributeInstance move = player.getAttribute(Attribute.MOVEMENT_SPEED);
        if (move != null) {
            move.removeModifier(moveKey);
            apply(move, moveKey, loadout.wornTotal(player, BountyRules.MOVE_SPEED));
        }
        AttributeInstance jump = player.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null) {
            jump.removeModifier(jumpKey);
            apply(jump, jumpKey, loadout.wornTotal(player, BountyRules.JUMP));
        }
    }

    private static void apply(AttributeInstance attribute, NamespacedKey key, double percent) {
        if (percent > 0) {
            attribute.addTransientModifier(
                    new AttributeModifier(key, percent / 100, AttributeModifier.Operation.MULTIPLY_SCALAR_1));
        }
    }

    /** A percent as a number from 0 to 1. */
    private static double fraction(double percent) {
        return Math.max(0, Math.min(1, percent / 100));
    }
}

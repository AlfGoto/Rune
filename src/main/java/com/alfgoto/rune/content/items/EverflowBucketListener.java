package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketEntityEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;

import java.util.function.Predicate;

/**
 * The Everflow Bucket click. Vanilla would empty the bucket, so every vanilla bucket event on it is cancelled and the
 * water is placed by hand: the item never changes. Nothing happens where water evaporates (the Nether); the action
 * bar says why. Fish and axolotls cannot be picked up, and dispensers refuse it.
 */
public final class EverflowBucketListener implements Listener {

    private static final double REACH = 5.0;

    private final ItemRegistry items;

    public EverflowBucketListener(ItemRegistry items) {
        this.items = items;
    }

    private boolean isEverflow(ItemStack stack) {
        return stack != null && items.of(stack).filter(i -> i.id().equals(EverflowBucketModule.ID)).isPresent();
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.RIGHT_CLICK_AIR) {
            return;
        }
        if (!isEverflow(event.getItem())) {
            return;
        }
        Block clicked = event.getClickedBlock();
        // Another plugin (claims, regions) already refused the block click. Air clicks always read as cancelled in
        // Bukkit, so the flag is only trusted when a block was clicked.
        boolean refused = clicked != null && event.useInteractedBlock() == Event.Result.DENY;
        // Always deny the item use: vanilla must never empty the bucket.
        event.setUseItemInHand(Event.Result.DENY);
        if (refused) {
            return;
        }
        Player player = event.getPlayer();
        // A door, a chest...: vanilla opens it and the bucket does nothing (Shift places water anyway).
        if (clicked != null && clicked.getType().isInteractable() && !isCauldron(clicked) && !player.isSneaking()) {
            return;
        }
        if (player.getWorld().isUltraWarm()) {
            player.sendActionBar(Component.translatable(
                            "rune.everflow_bucket.nether",
                            "The Everflow Bucket does not work here: the water would boil away.")
                    .color(NamedTextColor.RED));
            return;
        }
        BlockFace face = event.getBlockFace();
        if (clicked == null) {
            RayTraceResult hit = player.rayTraceBlocks(REACH, FluidCollisionMode.NEVER);
            if (hit == null || hit.getHitBlock() == null || hit.getHitBlockFace() == null) {
                return;
            }
            clicked = hit.getHitBlock();
            face = hit.getHitBlockFace();
        }
        ItemStack held = event.getItem();
        EquipmentSlot hand = event.getHand() == null ? EquipmentSlot.HAND : event.getHand();
        Block against = clicked;
        if (place(clicked, face, target -> canBuild(target, against, held, player, hand))) {
            player.swingHand(event.getHand());
            player.getWorld().playSound(clicked.getLocation().add(0.5, 0.5, 0.5), Sound.ITEM_BUCKET_EMPTY, 1f, 1f);
        }
    }

    /** Asks other plugins whether the player may build here. Water set by hand fires no place event on its own. */
    private static boolean canBuild(Block target, Block against, ItemStack held, Player player, EquipmentSlot hand) {
        BlockPlaceEvent place = new BlockPlaceEvent(target, target.getState(), against, held, player, true, hand);
        Bukkit.getPluginManager().callEvent(place);
        return !place.isCancelled() && place.canBuild();
    }

    private static boolean isCauldron(Block block) {
        return switch (block.getType()) {
            case CAULDRON, WATER_CAULDRON, LAVA_CAULDRON, POWDER_SNOW_CAULDRON -> true;
            default -> false;
        };
    }

    /** Fills a cauldron, waterlogs a block, or places a source on the clicked face. True when something changed. */
    private static boolean place(Block clicked, BlockFace face, Predicate<Block> allowed) {
        if (clicked.getType() == Material.CAULDRON) {
            if (!allowed.test(clicked)) {
                return false;
            }
            clicked.setType(Material.WATER_CAULDRON);
            Levelled data = (Levelled) clicked.getBlockData();
            data.setLevel(data.getMaximumLevel());
            clicked.setBlockData(data);
            return true;
        }
        if (clicked.getType() == Material.WATER_CAULDRON) {
            Levelled data = (Levelled) clicked.getBlockData();
            if (data.getLevel() >= data.getMaximumLevel() || !allowed.test(clicked)) {
                return false;
            }
            data.setLevel(data.getMaximumLevel());
            clicked.setBlockData(data);
            return true;
        }
        if (isCauldron(clicked)) {
            return false; // lava and powder snow cauldrons stay as they are
        }
        if (clicked.getBlockData() instanceof Waterlogged wet && !wet.isWaterlogged()) {
            if (!allowed.test(clicked)) {
                return false;
            }
            wet.setWaterlogged(true);
            clicked.setBlockData(wet);
            return true;
        }
        Block target = clicked.isReplaceable() ? clicked : clicked.getRelative(face);
        if (isWaterSource(target)) {
            return false;
        }
        if (!target.isEmpty() && !target.isReplaceable() && !target.isLiquid()) {
            return false;
        }
        if (!allowed.test(target)) {
            return false;
        }
        target.setType(Material.WATER);
        return true;
    }

    private static boolean isWaterSource(Block block) {
        return block.getType() == Material.WATER
                && block.getBlockData() instanceof Levelled level
                && level.getLevel() == 0;
    }

    // Safety nets: any vanilla bucket event on the Everflow Bucket is refused.

    @EventHandler(priority = EventPriority.HIGH)
    public void onEmpty(PlayerBucketEmptyEvent event) {
        if (isEverflow(event.getPlayer().getInventory().getItem(event.getHand()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onFill(PlayerBucketFillEvent event) {
        if (isEverflow(event.getPlayer().getInventory().getItem(event.getHand()))) {
            event.setCancelled(true);
        }
    }

    /** Fish and axolotls cannot be picked up into it. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onEntity(PlayerBucketEntityEvent event) {
        if (isEverflow(event.getOriginalBucket())) {
            event.setCancelled(true);
        }
    }

    /** A dispenser would empty it. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onDispense(BlockDispenseEvent event) {
        if (isEverflow(event.getItem())) {
            event.setCancelled(true);
        }
    }
}

package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import java.util.Optional;
import java.util.function.DoubleSupplier;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockFertilizeEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Custom crops (ADR 0006): planting the seed on farmland (Job Level needed), slower growth, and no bone meal.
 * The Harvest itself is a normal Job Action (its own entry in the Block Actions), and the drops are in
 * {@link CustomDropsListener}.
 */
final class CustomCropListener implements Listener {

    private final CustomBlocks blocks;
    private final CustomBlockRules rules;
    private final BlockTracker tracker;
    private final JobProgress progress;
    private final ItemRegistry items;
    private final DoubleSupplier random;

    CustomCropListener(
            CustomBlocks blocks,
            CustomBlockRules rules,
            BlockTracker tracker,
            JobProgress progress,
            ItemRegistry items,
            DoubleSupplier random) {
        this.blocks = blocks;
        this.rules = rules;
        this.tracker = tracker;
        this.progress = progress;
        this.items = items;
        this.random = random;
    }

    /** Right-click on the top of farmland with the seed: plants the crop. Too low a level: the seed is not used. */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlant(PlayerInteractEvent event) {
        Block soil = event.getClickedBlock();
        ItemStack seed = event.getItem();
        EquipmentSlot hand = event.getHand();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || soil == null || seed == null || hand == null
                || soil.getType() != Material.FARMLAND || event.getBlockFace() != BlockFace.UP
                || items.of(seed).isPresent()) {
            return;
        }
        Optional<CropRules> crop = rules.cropOfSeed(seed.getType());
        Block above = soil.getRelative(BlockFace.UP);
        if (crop.isEmpty() || !above.getType().isAir()) {
            return;
        }
        Optional<CustomBlock> custom = blocks.find(crop.get().id());
        if (custom.isEmpty()) {
            return;
        }
        Player player = event.getPlayer();
        if (progress.jobLevel(player.getUniqueId(), crop.get().job()) < crop.get().minLevel()) {
            event.setUseItemInHand(org.bukkit.event.Event.Result.DENY); // no eating the golden carrot
            Bukkit.getPluginManager().callEvent(
                    new CustomCropRefusedEvent(player, crop.get(), CustomCropRefusedEvent.Reason.LEVEL_TOO_LOW));
            return;
        }
        event.setCancelled(true); // no eating the seed on this click
        // Fire a BlockPlaceEvent first, so claims and protection plugins can refuse it. The tag is added after:
        // CustomBlockListener clears crop tags on a place event.
        BlockState replaced = above.getState();
        above.setType(custom.get().crop(), false);
        BlockPlaceEvent place = new BlockPlaceEvent(above, replaced, soil, seed, player, true, hand);
        Bukkit.getPluginManager().callEvent(place);
        if (place.isCancelled() || !place.canBuild()) {
            replaced.update(true, false);
            return;
        }
        blocks.place(above, custom.get());
        // Planted like a vanilla seed: a crop counts when it grew, not when it was planted.
        tracker.clear(above);
        tracker.add(above, BlockTag.PLACED);
        if (player.getGameMode() != GameMode.CREATIVE) {
            seed.setAmount(seed.getAmount() - 1);
            player.getInventory().setItem(hand, seed.getAmount() > 0 ? seed : null);
        }
        player.swingHand(hand);
        above.getWorld().playSound(above.getLocation(), Sound.ITEM_CROP_PLANT, 1f, 1f);
    }

    /** One vanilla growth step in {@code slowdown} goes through. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onGrow(BlockGrowEvent event) {
        crop(event.getBlock()).ifPresent(crop -> {
            if (random.getAsDouble() >= crop.growChance()) {
                event.setCancelled(true);
            }
        });
    }

    /** No bone meal: the whole point of a slow crop is to grow it in a big field. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFertilize(BlockFertilizeEvent event) {
        crop(event.getBlock()).ifPresent(crop -> {
            event.setCancelled(true);
            if (event.getPlayer() != null) {
                Bukkit.getPluginManager().callEvent(new CustomCropRefusedEvent(
                        event.getPlayer(), crop, CustomCropRefusedEvent.Reason.NO_BOOST));
            }
        });
    }

    private Optional<CropRules> crop(Block block) {
        return blocks.at(block).filter(CustomBlock::isCrop).map(CustomBlock::id).flatMap(rules::crop);
    }
}

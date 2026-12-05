package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import java.util.List;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Replaces a Custom Block's vanilla drops (a note block, carrots) with its own, first, so the drop Runes (Fortune,
 * Magnet...) then work on the real drops. A solid drops its item to a pickaxe of its Harvest Tier and nothing to
 * anything else. A ripe crop drops {@code minDrops..maxDrops} seeds, a young one its seed back.
 */
final class CustomDropsListener implements Listener {

    private final CustomBlocks blocks;
    private final CustomBlockRules rules;
    private final ItemRegistry items;
    private final CustomMiningListener mining;
    /** (min, max) → a whole number in [min, max]. */
    private final IntBinaryOperator roll;

    /** The crop broken this tick: Custom Blocks clears its tag at MONITOR, before the drop event. */
    private Block cropBlock;
    private CropRules cropRules;
    private boolean cropRipe;

    CustomDropsListener(
            CustomBlocks blocks,
            CustomBlockRules rules,
            ItemRegistry items,
            CustomMiningListener mining,
            IntBinaryOperator roll) {
        this.blocks = blocks;
        this.rules = rules;
        this.items = items;
        this.mining = mining;
        this.roll = roll;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        cropBlock = null;
        Block block = event.getBlock();
        Optional<CustomBlock> custom = blocks.at(block);
        if (custom.isEmpty() || !custom.get().isCrop()) {
            return;
        }
        Optional<CropRules> crop = rules.crop(custom.get().id());
        if (crop.isEmpty()) {
            return;
        }
        cropBlock = block;
        cropRules = crop.get();
        cropRipe = block.getBlockData() instanceof Ageable ageable && ageable.getAge() >= ageable.getMaximumAge();
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        boolean crop = cropBlock != null && cropBlock.equals(event.getBlock());
        Block brokenCrop = cropBlock;
        cropBlock = null;
        if (crop && brokenCrop != null) {
            int amount = cropRipe ? roll.applyAsInt(cropRules.minDrops(), cropRules.maxDrops()) : 1;
            replace(event.getItems(), new ItemStack(cropRules.seed(), amount));
            return;
        }
        Optional<SolidRules> solid = blocks.solid(event.getBlockState().getBlockData())
                .map(CustomBlock::id)
                .flatMap(rules::solid);
        if (solid.isEmpty()) {
            return;
        }
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (!mining.harvests(solid.get(), tool)) {
            event.getItems().clear();
            return;
        }
        Optional<ItemStack> drop = items.find(solid.get().itemId()).map(item -> items.create(item, 1));
        if (drop.isEmpty()) {
            event.getItems().clear();
            return;
        }
        replace(event.getItems(), drop.get());
    }

    /** The first dropped entity carries {@code stack}; the others are dropped. */
    private static void replace(List<Item> dropped, ItemStack stack) {
        if (dropped.isEmpty()) {
            return;
        }
        dropped.get(0).setItemStack(stack);
        dropped.subList(1, dropped.size()).clear();
    }
}

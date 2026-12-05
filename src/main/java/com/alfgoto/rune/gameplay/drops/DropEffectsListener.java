package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.gameplay.drops.DropRules.Mode;
import com.alfgoto.rune.gameplay.drops.DropRules.Stack;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Applies Fortune, Smelt and Silk Touch to the drops of a block a player breaks with a Rune Tool. The rules are in
 * {@link DropRules}; the Runes installed on the tool are read with {@link ToolLoadout#sources}.
 */
public final class DropEffectsListener implements Listener {

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Smelting smelting;
    private final DoubleSupplier random;
    private final BlockTracker tracker;
    /** True for a Custom Block (ADR 0006): it makes its own drops, so Silk Touch leaves it alone. */
    private final Predicate<Block> customBlock;

    /** The block just broken, if it was tagged {@code placed}. The drop event follows the break event at once. */
    private Block placedBreak;

    /** The block just broken, if it was tagged {@code grown-bonemeal}. Read in the break event, like the one above. */
    private Block bonemealBreak;

    public DropEffectsListener(
            ItemRegistry items,
            ToolLoadout loadout,
            Smelting smelting,
            DoubleSupplier random,
            BlockTracker tracker) {
        this(items, loadout, smelting, random, tracker, block -> false);
    }

    public DropEffectsListener(
            ItemRegistry items,
            ToolLoadout loadout,
            Smelting smelting,
            DoubleSupplier random,
            BlockTracker tracker,
            Predicate<Block> customBlock) {
        this.items = items;
        this.loadout = loadout;
        this.smelting = smelting;
        this.random = random;
        this.tracker = tracker;
        this.customBlock = customBlock;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (items.of(tool).isEmpty()) {
            return;
        }
        boolean placed = placedBreak != null && placedBreak.equals(event.getBlock());
        placedBreak = null;
        boolean bonemeal = bonemealBreak != null && bonemealBreak.equals(event.getBlock());
        bonemealBreak = null;
        if (FarmingCrops.AGE_CROPS.contains(event.getBlockState().getType())
                && event.getBlockState().getBlockData() instanceof Ageable crop) {
            // Crops follow the growth rule, not the placed rule (docs/jobs/farming.md): a planted crop counts,
            // a young one gives no Fortune and no Smelt.
            // A bone-meal crop gets neither: same idea as its x0.25 XP (docs/design-decisions.md, "Anti-exploit").
            if (bonemeal || crop.getAge() < crop.getMaximumAge()) {
                return;
            }
        } else if (placed) {
            return; // a block the player placed: no Fortune, no Smelt (Silk Touch is handled in onBreak)
        }
        List<Stacking.Source> sources = loadout.sources(tool, event.getPlayer());
        switch (DropRules.mode(sources)) {
            case UNCHANGED -> {}
            case SILK -> {} // handled in onBreak
            case CHANGED -> change(event, sources);
        }
    }

    /**
     * Silk Touch: the block drops what a vanilla Silk Touch version of the held tool would give. The vanilla drops
     * are turned off and made here, so blocks that vanilla drops nothing for (glass) still work. The copy of the
     * tool keeps its own Harvest Tier.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        // Read the tag here: Block Tracking clears it at MONITOR, before the drop event.
        placedBreak = tracker.has(event.getBlock(), BlockTag.PLACED) ? event.getBlock() : null;
        bonemealBreak = tracker.has(event.getBlock(), BlockTag.GROWN_BONEMEAL) ? event.getBlock() : null;
        if (items.of(tool).isEmpty() || customBlock.test(event.getBlock())
                || DropRules.mode(loadout.sources(tool, event.getPlayer())) != Mode.SILK) {
            return;
        }
        ItemStack silkTool = tool.clone();
        silkTool.addUnsafeEnchantment(Enchantment.SILK_TOUCH, 1);
        Block block = event.getBlock();
        var wanted = block.getDrops(silkTool, event.getPlayer());
        event.setDropItems(false);
        for (ItemStack stack : wanted) {
            block.getWorld().dropItemNaturally(block.getLocation(), stack);
        }
    }

    private void change(BlockDropItemEvent event, List<Stacking.Source> sources) {
        List<Item> dropped = event.getItems();
        List<Stack<Material>> stacks = new ArrayList<>();
        for (Item item : dropped) {
            stacks.add(new Stack<>(item.getItemStack().getType(), item.getItemStack().getAmount()));
        }
        List<Stack<Material>> result = DropRules.apply(sources, stacks, smelting::smelt, random);
        for (int i = 0; i < dropped.size(); i++) {
            ItemStack original = dropped.get(i).getItemStack();
            Stack<Material> changed = result.get(i);
            if (original.getType() == changed.item() && original.getAmount() == changed.amount()) {
                continue; // nothing changed: keep the stack and its data
            }
            if (original.getType() == changed.item()) {
                // Same item, new amount: keep the data (shulker contents, banner patterns...).
                ItemStack copy = original.clone();
                copy.setAmount(changed.amount());
                dropped.get(i).setItemStack(copy);
            } else {
                // Smelted into another item: the old item's data does not apply.
                dropped.get(i).setItemStack(new ItemStack(changed.item(), changed.amount()));
            }
        }
    }
}

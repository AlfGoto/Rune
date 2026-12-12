package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.DoubleSupplier;
import org.bukkit.Material;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Double harvest (Horn of Plenty Trait): a Harvest has a chance to drop twice what it normally does. The effect is a
 * percent chance and stacks (Stacking): each full 100 is a guaranteed double. Only a Harvest counts: a crop at its last
 * growth stage, or a grown fruit or stack plant the player did not place.
 * A crop grown with bone meal is left alone, like Fortune (one rule: {@code BlockOrigin.mayMultiply}).
 */
public final class DoubleHarvestListener implements Listener {

    /** Effect id: percent chance to double a harvest. */
    public static final String ID = "double_harvest";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Triggers triggers;
    private final DoubleSupplier random;

    public DoubleHarvestListener(ItemRegistry items, ToolLoadout loadout, Triggers triggers, DoubleSupplier random) {
        this.items = items;
        this.loadout = loadout;
        this.triggers = triggers;
        this.random = random;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        boolean multiply = triggers.originOf(event.getBlock()).mayMultiply();
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (items.of(tool).isEmpty() || !isHarvest(event, multiply)) {
            return;
        }
        int extra = Stacking.rolls(Stacking.total(ID, loadout.sources(tool, event.getPlayer())), random);
        if (extra <= 0) {
            return;
        }
        for (Item item : event.getItems()) {
            ItemStack stack = item.getItemStack();
            stack.setAmount(Math.min(stack.getMaxStackSize(), stack.getAmount() * (1 + extra)));
            item.setItemStack(stack);
        }
    }

    private static boolean isHarvest(BlockDropItemEvent event, boolean multiply) {
        Material type = event.getBlockState().getType();
        if (FarmingCrops.AGE_CROPS.contains(type)) {
            return multiply
                    && event.getBlockState().getBlockData() instanceof Ageable age
                    && age.getAge() == age.getMaximumAge();
        }
        return multiply
                && (FarmingCrops.GROWN_PLANTS.contains(type)
                        || FarmingCrops.STEM_FRUITS.contains(type)
                        || FarmingCrops.STACK_PLANTS.contains(type));
    }
}

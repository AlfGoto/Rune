package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.DoubleSupplier;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Extra gourds (Cornucopia Hoe Trait): a grown pumpkin or melon drops more. The effect is a percent and stacks
 * (Stacking): 50 means each drop stack gets +50%, rounded with a random roll (a pumpkin: 50% chance of a second one).
 * Only fruits grown by a stem count: a fruit the player placed gives nothing (docs/jobs/farming.md).
 */
public final class BountifulGourdsListener implements Listener {

    /** Effect id: percent of extra drops from a grown pumpkin or melon. */
    public static final String ID = "bountiful_gourds";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Triggers triggers;
    private final DoubleSupplier random;

    public BountifulGourdsListener(
            ItemRegistry items, ToolLoadout loadout, Triggers triggers, DoubleSupplier random) {
        this.items = items;
        this.loadout = loadout;
        this.triggers = triggers;
        this.random = random;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        boolean multiply = triggers.originOf(event.getBlock()).mayMultiply();
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (!multiply || !FarmingCrops.STEM_FRUITS.contains(event.getBlockState().getType())
                || items.of(tool).isEmpty()) {
            return;
        }
        double percent = Stacking.total(ID, loadout.sources(tool, event.getPlayer()));
        if (percent <= 0) {
            return;
        }
        for (Item item : event.getItems()) {
            ItemStack stack = item.getItemStack();
            stack.setAmount(stack.getAmount() + extra(stack.getAmount(), percent, random.getAsDouble()));
            item.setItemStack(stack);
        }
    }

    /** {@code amount × percent / 100}, rounded down, plus one more when the roll (0 to 1) is under the remainder. */
    static int extra(int amount, double percent, double roll) {
        double exact = amount * percent / 100.0;
        int whole = (int) Math.floor(exact);
        return roll < exact - whole ? whole + 1 : whole;
    }
}

package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.StoneFamily;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.function.DoubleSupplier;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Triple ores (Briseroc Trait): when an ore drops its items, there is a chance that every drop is tripled.
 * The chance is a percent and stacks (Stacking). One roll per block; above 100% it always triples, never more.
 * Ores the player placed are left alone. Runs before Magnet, so the tripled drops are the ones pulled.
 */
public final class TripleOresListener implements Listener {

    /** Effect id: chance in percent that an ore's drops are tripled. */
    public static final String ID = "triple_ores";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Triggers triggers;
    private final DoubleSupplier random;

    public TripleOresListener(ItemRegistry items, ToolLoadout loadout, Triggers triggers, DoubleSupplier random) {
        this.items = items;
        this.loadout = loadout;
        this.triggers = triggers;
        this.random = random;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrops(BlockDropItemEvent event) {
        boolean multiply = triggers.originOf(event.getBlock()).mayMultiply();
        ItemStack tool = event.getPlayer().getInventory().getItemInMainHand();
        if (!multiply || !StoneFamily.isOre(event.getBlockState().getType()) || items.of(tool).isEmpty()) {
            return;
        }
        double chance = Stacking.total(ID, loadout.sources(tool, event.getPlayer()));
        if (chance <= 0 || Stacking.rolls(chance, random) == 0) {
            return;
        }
        for (Item item : event.getItems()) {
            ItemStack tripled = item.getItemStack().clone();
            tripled.setAmount(tripled.getAmount() * 3);
            item.setItemStack(tripled);
        }
    }
}

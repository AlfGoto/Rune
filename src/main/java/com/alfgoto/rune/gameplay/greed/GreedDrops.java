package com.alfgoto.rune.gameplay.greed;

import com.alfgoto.rune.gameplay.drops.DropContext;
import com.alfgoto.rune.gameplay.drops.DropPipeline;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import org.bukkit.entity.Item;
import org.bukkit.inventory.ItemStack;

/**
 * Greed on blocks: every drop of a natural block is multiplied (Multiply stage). A placed block never multiplies
 * ({@code origin.mayMultiply()}). Items that are Rune items (Runes, Blueprints...) are left alone. Finds and Caches
 * are not in the drop event, so Greed never sees them.
 */
public final class GreedDrops implements DropPipeline.Step {

    /** Effect-look id when Greed multiplies something. */
    public static final String LOOK = "greed";

    private final ItemRegistry items;
    private final ActiveEffects active;
    private final GreedRules rules;

    public GreedDrops(ItemRegistry items, ActiveEffects active, GreedRules rules) {
        this.items = items;
        this.active = active;
        this.rules = rules;
    }

    @Override
    public void apply(DropContext context) {
        if (!context.origin().mayMultiply() || items.of(context.tool()).isEmpty()) {
            return;
        }
        int rank = (int) Math.round(Stacking.total(GreedRules.ID, active.tool(context.player())));
        if (rank <= 0) {
            return;
        }
        boolean changed = false;
        for (Item item : context.event().getItems()) {
            ItemStack stack = item.getItemStack();
            if (items.of(stack).isPresent()) {
                continue;
            }
            ItemStack more = stack.clone();
            more.setAmount(rules.multiply(stack.getAmount(), rank));
            item.setItemStack(more);
            changed = true;
        }
        if (changed) {
            EffectUsedEvent.fire(
                    context.player(), LOOK, context.event().getBlock().getLocation().add(0.5, 0.5, 0.5), List.of(), 0);
        }
    }
}

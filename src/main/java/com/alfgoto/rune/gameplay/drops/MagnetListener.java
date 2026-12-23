package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Magnet: the drops of a block broken with a Rune Tool go straight into the inventory, and so do the dropped items
 * lying within the Magnet radius of the first block of the area use (Rune Caches and drops of a multi-block break). What does not fit
 * stays on the ground. Items a player threw are left alone.
 */
public final class MagnetListener implements DropPipeline.Step {

    /** Effect id of Magnet: the pull radius, in blocks. */
    public static final String ID = "magnet";

    /** Effect id of the Ender Trait: on/off. Any value above 0 sends the block's drops to the Ender Chest. */
    public static final String ENDER = "ender_drops";

    private final ItemRegistry items;
    private final ActiveEffects active;
    /** Runs a task on the next tick (an area break is finished by then). */
    private final Consumer<Runnable> later;
    /** Players whose sweep of the nearby items is already waiting: one sweep per area use, not one per block. */
    private final Set<UUID> sweeping = new HashSet<>();

    public MagnetListener(ItemRegistry items, ActiveEffects active, Consumer<Runnable> later) {
        this.items = items;
        this.active = active;
        this.later = later;
    }

    /**
     * The Route step of the {@link DropPipeline}: after Fortune, Smelt and the multipliers, so the changed drops are
     * the ones pulled. The drops of the block go to the inventory at once. The items lying around are swept once per
     * area use: the first block asks for the sweep, the blocks after it in the same tick share it.
     */
    @Override
    public void apply(DropContext context) {
        BlockDropItemEvent event = context.event();
        Player player = context.player();
        ItemStack tool = context.tool();
        if (items.of(tool).isEmpty()) {
            return;
        }
        var sources = active.tool(player);
        if (Stacking.total(ENDER, sources) > 0) {
            pull(player.getEnderChest(), event.getItems().iterator(), true); // what does not fit stays on the ground
        }
        double radius = Stacking.total(ID, sources);
        if (radius <= 0) {
            return;
        }
        pull(player.getInventory(), event.getItems().iterator(), true);
        UUID id = player.getUniqueId();
        if (sweeping.add(id)) {
            Location center = event.getBlock().getLocation().add(0.5, 0.5, 0.5);
            later.accept(() -> {
                sweeping.remove(id);
                if (player.isOnline()) {
                    sweep(player, center, radius, item -> true);
                }
            });
        }
    }

    /**
     * Pulls the {@code wanted} items lying within {@code radius} of {@code center}, never the ones a player threw.
     * A player's death drops have no thrower: {@code wanted} must leave them out if they must stay.
     */
    public static void sweep(Player player, Location center, double radius, Predicate<Item> wanted) {
        Collection<Item> nearby = center.getWorld()
                .getNearbyEntities(center, radius, radius, radius)
                .stream()
                .filter(Item.class::isInstance)
                .map(Item.class::cast)
                .filter(item -> item.getThrower() == null)
                .filter(wanted)
                .toList();
        pull(player.getInventory(), nearby.iterator(), false);
    }

    /**
     * Puts each item in the inventory. When it all fits, it is taken away; else it keeps the part that did not fit.
     * Items of the event are not in the world yet, so they leave the event's list (never dropped, never pulled twice).
     */
    public static void pull(Inventory inventory, Iterator<Item> iterator, boolean fromEvent) {
        while (iterator.hasNext()) {
            Item item = iterator.next();
            Map<Integer, ItemStack> left = inventory.addItem(item.getItemStack());
            if (left.isEmpty()) {
                if (fromEvent) {
                    iterator.remove();
                } else {
                    item.remove();
                }
            } else {
                item.setItemStack(left.values().iterator().next());
            }
        }
    }
}

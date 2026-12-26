package com.alfgoto.rune.gameplay.drops;

import java.util.Objects;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ItemMergeEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.Nullable;

/**
 * Who a ground item belongs to: the player whose break or kill made it. Magnet pulls only the items of its own player
 * (never a death drop, a friend's drop, or an item that was already lying there).
 *
 * <p>Two ways to mark an item: {@link #drop} for an item you spawn yourself, {@link #claim} to run vanilla code
 * (such as {@code breakNaturally}) whose spawned items belong to the player.
 */
public final class DropOwner implements Listener {

    private static final NamespacedKey OWNER = new NamespacedKey("rune", "drop_owner");

    /** The player whose {@link #claim} is running (the main thread only), or null. */
    private static Player claiming;

    /** Drops the stack like {@code dropItemNaturally}, and marks it as the player's (no mark for a null owner). */
    public static Item drop(@Nullable Player owner, Location at, ItemStack stack) {
        Item item = at.getWorld().dropItemNaturally(at, stack);
        mark(item, owner);
        return item;
    }

    /** Marks an item as the player's (nothing for a null owner). */
    private static void mark(Item item, @Nullable Player owner) {
        if (owner != null) {
            item.getPersistentDataContainer().set(OWNER, PersistentDataType.STRING, owner.getUniqueId().toString());
        }
    }

    /** Runs {@code action}: every item it spawns belongs to the player. */
    public static void claim(Player owner, Runnable action) {
        Player before = claiming;
        claiming = owner;
        try {
            action.run();
        } finally {
            claiming = before;
        }
    }

    /** True when the item was made by a break or kill of this player. */
    public static boolean isOwnedBy(Item item, Player player) {
        return player.getUniqueId().toString().equals(ownerOf(item));
    }

    private static @Nullable String ownerOf(Item item) {
        return item.getPersistentDataContainer().get(OWNER, PersistentDataType.STRING);
    }

    /** Stacks with different owners never merge: a merged stack would carry one mark and could be stolen. */
    @EventHandler(ignoreCancelled = true)
    public void onMerge(ItemMergeEvent event) {
        if (!Objects.equals(ownerOf(event.getEntity()), ownerOf(event.getTarget()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onSpawn(ItemSpawnEvent event) {
        if (claiming != null) {
            mark(event.getEntity(), claiming);
        }
    }
}

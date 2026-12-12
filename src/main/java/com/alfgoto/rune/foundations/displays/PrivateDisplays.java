package com.alfgoto.rune.foundations.displays;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;

/**
 * Things only one player can see: a block display, a text display (can ride an entity) and a fake
 * block.
 *
 * <p>Displays are not saved with the world. Everything a player owns is removed when the player
 * leaves, when the chunk it sits in unloads, and when the plugin stops (see {@link
 * PrivateDisplaysModule}). Every {@link Handle} can be removed early, any number of times.
 */
public final class PrivateDisplays {

    private final Plugin plugin;
    private final Map<UUID, Set<Item>> items = new HashMap<>();

    public PrivateDisplays(Plugin plugin) {
        this.plugin = plugin;
    }

    /** One thing shown to one player. */
    public interface Handle {
        /** Removes it now. Does nothing if already removed. */
        void remove();

        /** True once removed, by the owner of the handle or by the service (quit, chunk unload, stop). */
        boolean isRemoved();
    }

    /** A display shown to one player, and the way to remove it. */
    public record Shown<T extends Entity>(T entity, Handle handle) implements Handle {
        @Override
        public void remove() {
            handle.remove();
        }

        @Override
        public boolean isRemoved() {
            return handle.isRemoved();
        }
    }

    /**
     * Shows a block display to one player.
     *
     * @param setup runs on the display before it is shown (transformation, glow, brightness...)
     */
    public Shown<BlockDisplay> showBlock(Player player, Location at, BlockData data, Consumer<BlockDisplay> setup) {
        BlockDisplay display = at.getWorld().spawn(at, BlockDisplay.class, d -> {
            hide(d);
            d.setBlock(data);
            setup.accept(d);
            player.showEntity(plugin, d);
        });
        return new Shown<>(display, track(player, display::getLocation, display::remove));
    }

    /** Shows a text display to one player. */
    public Shown<TextDisplay> showText(Player player, Location at, Component text, Consumer<TextDisplay> setup) {
        TextDisplay display = at.getWorld().spawn(at, TextDisplay.class, d -> {
            hide(d);
            d.text(text);
            setup.accept(d);
            player.showEntity(plugin, d);
        });
        return new Shown<>(display, track(player, display::getLocation, display::remove));
    }

    /** Shows a text display riding {@code vehicle}, so it follows without a per-tick move. */
    public Shown<TextDisplay> showTextOn(Player player, Entity vehicle, Component text, Consumer<TextDisplay> setup) {
        Shown<TextDisplay> shown = showText(player, vehicle.getLocation(), text, setup);
        vehicle.addPassenger(shown.entity());
        return shown;
    }

    /**
     * Shows a fake block to one player. Removing it sends the real block back.
     *
     * @return a handle to remove it early
     */
    public Handle fakeBlock(Player player, Location at, BlockData data) {
        Location where = at.clone();
        player.sendBlockChange(where, data);
        return track(player, () -> where, () -> {
            if (player.isOnline()) {
                player.sendBlockChange(where, where.getBlock().getBlockData());
            }
        });
    }

    /** Removes everything one player owns, now. */
    public void clear(UUID playerId) {
        Set<Item> owned = items.remove(playerId);
        if (owned != null) {
            new ArrayList<>(owned).forEach(Item::remove);
        }
    }

    /** Removes everything of every player, now. */
    public void clearAll() {
        for (UUID id : List.copyOf(items.keySet())) {
            clear(id);
        }
    }

    /** Removes everything that sits in an unloading chunk. */
    public void clearChunk(Chunk chunk) {
        List<Item> inChunk = new ArrayList<>();
        for (Set<Item> owned : items.values()) {
            for (Item item : owned) {
                Location l = item.where.get();
                if (l.getWorld() != null
                        && l.getWorld().equals(chunk.getWorld())
                        && (l.getBlockX() >> 4) == chunk.getX()
                        && (l.getBlockZ() >> 4) == chunk.getZ()) {
                    inChunk.add(item);
                }
            }
        }
        // Removing edits the maps, so it happens after the loops.
        inChunk.forEach(Item::remove);
    }

    /** Number of things a player currently sees from this service. */
    public int count(UUID playerId) {
        return items.getOrDefault(playerId, Set.of()).size();
    }

    private static void hide(org.bukkit.entity.Display display) {
        display.setVisibleByDefault(false);
        display.setPersistent(false);
    }

    private Item track(Player player, Supplier<Location> where, Runnable cleanup) {
        UUID id = player.getUniqueId();
        Set<Item> owned = items.computeIfAbsent(id, k -> new HashSet<>());
        Item item = new Item(id, where, cleanup, owned);
        owned.add(item);
        return item;
    }

    private final class Item implements Handle {
        private final UUID owner;
        private final Supplier<Location> where;
        private final Runnable cleanup;
        private final Set<Item> ownerSet;
        private boolean removed;

        private Item(UUID owner, Supplier<Location> where, Runnable cleanup, Set<Item> ownerSet) {
            this.owner = owner;
            this.where = where;
            this.cleanup = cleanup;
            this.ownerSet = ownerSet;
        }

        @Override
        public boolean isRemoved() {
            return removed;
        }

        @Override
        public void remove() {
            if (removed) {
                return;
            }
            removed = true;
            ownerSet.remove(this);
            if (ownerSet.isEmpty()) {
                items.remove(owner, ownerSet);
            }
            cleanup.run();
        }
    }
}

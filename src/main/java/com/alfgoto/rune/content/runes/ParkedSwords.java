package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.storage.ItemStackCodec;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The parked Flying Sword (docs/jobs/combat-archery.md): where the sword stays when the flight ends. It leaves the
 * inventory and hangs in the air under the player's feet: the big {@link ItemDisplay} shows it, an invisible
 * <b>boat</b> is the solid part (a thin platform that can sit at any height; it is not a mob, so no mob system sees
 * it). The owner takes it back with a click on the boat.
 *
 * <p>The sword can never be lost: the item lives in memory <b>and</b> in the owner's data (saved with the player), so
 * a crash gives it back on join. Both entities are not persistent; if one is gone, the sword goes back at once.
 */
final class ParkedSwords {

    /** The thickness of the item model's plane, in blocks, before the scale (a 2D item is 1/16 thick). */
    private static final double MODEL_THICKNESS = 1.0 / 16.0;

    /** One parked sword. */
    record Parked(
            UUID owner,
            ItemStack sword,
            Runnable removeEntities,
            BooleanSupplier intact,
            @Nullable Boat boat) {}

    private final Plugin plugin;
    private final NamespacedKey ownerKey;
    private final NamespacedKey savedKey;
    private final Map<UUID, Parked> parked = new HashMap<>();

    ParkedSwords(Plugin plugin) {
        this.plugin = plugin;
        this.ownerKey = new NamespacedKey(plugin, "parked_sword_owner");
        this.savedKey = new NamespacedKey(plugin, "parked_sword_saved");
    }

    // ---- pure maths (tested without a server) ----

    /** The y of the sword's top surface: {@code gap} below the feet. */
    static double surfaceY(double feetY, double gap) {
        return feetY - gap;
    }

    /** The y of the display's centre: its plane is {@code scale / 16} thick, so the top is half of it higher. */
    static double displayY(double surfaceY, double scale) {
        return surfaceY - scale * MODEL_THICKNESS / 2.0;
    }

    /** The y a boat is spawned at so its top is at {@code surfaceY}. */
    static double boatY(double surfaceY, double boatHeight) {
        return surfaceY - boatHeight;
    }

    /** Whether two stacks are the same sword (damage and amount do not count: the sword may have been used). */
    static boolean sameSword(@Nullable ItemStack a, @Nullable ItemStack b) {
        if (a == null || b == null || a.getType().isAir() || a.getType() != b.getType()) {
            return false;
        }
        ItemStack left = a.clone();
        ItemStack right = b.clone();
        left.setAmount(1);
        right.setAmount(1);
        if (left.getItemMeta() instanceof Damageable damageable) {
            damageable.setDamage(0);
            left.setItemMeta(damageable);
        }
        if (right.getItemMeta() instanceof Damageable damageable) {
            damageable.setDamage(0);
            right.setItemMeta(damageable);
        }
        return left.isSimilar(right);
    }

    /**
     * Puts the sword in the inventory of {@code player}; what does not fit is dropped at their feet. Never lost.
     * Returns true when it all went into the inventory.
     */
    static boolean giveBack(Player player, ItemStack sword) {
        Map<Integer, ItemStack> left = player.getInventory().addItem(sword);
        left.values().forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
        return left.isEmpty();
    }

    /** Takes the sword out of the inventory: the remembered slot first, then any slot. Null when it is not there. */
    static @Nullable ItemStack takeFrom(PlayerInventory inventory, int slot, ItemStack like) {
        if (slot >= 0 && slot < inventory.getSize() && sameSword(inventory.getItem(slot), like)) {
            ItemStack found = inventory.getItem(slot);
            inventory.setItem(slot, null);
            return found;
        }
        ItemStack[] contents = inventory.getContents();
        for (int i = 0; i < contents.length; i++) {
            if (sameSword(contents[i], like)) {
                ItemStack found = contents[i];
                inventory.setItem(i, null);
                return found;
            }
        }
        return null;
    }

    // ---- the parked swords ----

    boolean has(UUID owner) {
        return parked.containsKey(owner);
    }

    @Nullable Parked of(UUID owner) {
        return parked.get(owner);
    }

    /** The owner of a parked boat, or null when the entity is not one. */
    @Nullable UUID ownerOfBoat(Entity entity) {
        String text = entity.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        return text == null ? null : UUID.fromString(text);
    }

    /**
     * Spawns the solid part first (so the player never falls through), then parks the display: it leaves the player,
     * lies at {@code surfaceY} with the direction it had. The sword is saved in the owner's data.
     */
    Parked park(Player owner, ItemStack sword, ItemDisplay display, Location feet, double gap, double scale) {
        World world = feet.getWorld();
        double surface = surfaceY(feet.getY(), gap);
        Boat boat = spawnBoat(world, feet.getX(), feet.getZ(), surface, owner.getUniqueId());
        Transformation was = display.getTransformation();
        display.leaveVehicle();
        display.setInterpolationDuration(0);
        display.setInterpolationDelay(0);
        display.teleport(new Location(world, feet.getX(), displayY(surface, scale), feet.getZ()));
        display.setTransformation(new Transformation(
                new Vector3f(), was.getLeftRotation(), was.getScale(), was.getRightRotation()));
        ItemStack single = sword.clone();
        single.setAmount(1);
        owner.getPersistentDataContainer()
                .set(savedKey, PersistentDataType.STRING, ItemStackCodec.encode(new ItemStack[] {single}));
        Parked entry = new Parked(
                owner.getUniqueId(),
                single,
                () -> {
                    display.remove();
                    boat.remove();
                },
                () -> display.isValid() && boat.isValid(),
                boat);
        parked.put(owner.getUniqueId(), entry);
        return entry;
    }

    private Boat spawnBoat(World world, double x, double z, double surface, UUID owner) {
        // Spawn high enough to read the height, then place so the top is at the surface.
        Boat boat = (Boat) world.spawnEntity(new Location(world, x, surface, z), EntityType.OAK_BOAT);
        boat.teleport(new Location(world, x, boatY(surface, boat.getHeight()), z));
        boat.setPersistent(false);
        boat.setGravity(false);
        boat.setInvulnerable(true);
        boat.setSilent(true);
        boat.setInvisible(true);
        boat.setVelocity(new Vector());
        boat.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.toString());
        return boat;
    }

    /** Removes the parked sword's entities and forgets it. Returns the sword, or null when there was none. */
    @Nullable ItemStack remove(UUID owner, @Nullable Player online) {
        Parked entry = parked.remove(owner);
        if (entry == null) {
            return null;
        }
        entry.removeEntities().run();
        if (online != null) {
            online.getPersistentDataContainer().remove(savedKey);
        }
        return entry.sword();
    }

    /** True while both entities of the parked sword are still there. */
    static boolean intact(Parked entry) {
        return entry.intact().getAsBoolean();
    }

    /** Keeps the platform still (a boat can be nudged). Cheap: a position check. */
    static void holdStill(Parked entry) {
        Boat boat = entry.boat();
        if (boat == null) {
            return;
        }
        Vector velocity = boat.getVelocity();
        if (velocity.lengthSquared() > 1e-6) {
            boat.setVelocity(new Vector());
        }
    }

    /** The sword saved in the player's data after a crash: returned and cleared (the join check). Null when none. */
    @Nullable ItemStack takeSaved(Player player) {
        String text = player.getPersistentDataContainer().get(savedKey, PersistentDataType.STRING);
        if (text == null) {
            return null;
        }
        player.getPersistentDataContainer().remove(savedKey);
        ItemStack[] items = ItemStackCodec.decode(text);
        return items.length == 0 || items[0].getType().isAir() ? null : items[0];
    }

    /** Parks a sword with no entities (tests, or an owner whose entities are gone). */
    Parked adopt(UUID owner, ItemStack sword, Runnable removeEntities, BooleanSupplier intact) {
        Parked entry = new Parked(owner, sword, removeEntities, intact, null);
        parked.put(owner, entry);
        return entry;
    }

    /**
     * The sword goes back to its owner (clicked, quit, world change, plugin stop, broken entities): entities gone, the
     * saved copy cleared, the sword in the inventory (dropped at the feet when full). False when nothing was parked.
     */
    boolean returnToInventory(Player owner) {
        ItemStack sword = remove(owner.getUniqueId(), owner);
        if (sword == null) {
            return false;
        }
        giveBack(owner, sword);
        return true;
    }

    /** The owner died: the sword is dropped with the rest of their items, or kept with them on keepInventory. */
    boolean returnOnDeath(PlayerDeathEvent event) {
        Player owner = event.getEntity();
        ItemStack sword = remove(owner.getUniqueId(), owner);
        if (sword == null) {
            return false;
        }
        if (event.getKeepInventory()) {
            giveBack(owner, sword);
        } else {
            event.getDrops().add(sword);
        }
        return true;
    }

    /** Every owner with a parked sword (a copy, safe to loop while removing). */
    List<UUID> owners() {
        return List.copyOf(parked.keySet());
    }

    Plugin plugin() {
        return plugin;
    }
}

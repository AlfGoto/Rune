package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.storage.ItemStackCodec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.Shulker;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The parked Flying Sword (docs/jobs/combat-archery.md): where the sword stays when the flight ends. It leaves the
 * inventory and hangs in the air under the player's feet: the big {@link ItemDisplay} shows it, and a <b>row of small
 * invisible Shulkers</b> along the blade is the solid part. Each Shulker rides its own invisible display, so it keeps
 * any height (a free Shulker snaps to the block grid). The Shulkers are tagged ({@link IgnoredMobs}): no Rune
 * targets, buffs or counts them. The owner takes the sword back with a click on any part.
 *
 * <p>The sword can never be lost: the item lives in memory <b>and</b> in the owner's data (saved with the player), so
 * a crash gives it back on join. All entities are not persistent; if one is gone, the sword goes back at once.
 */
final class ParkedSwords {

    /** The thickness of the item model's plane, in blocks, before the scale (a 2D item is 1/16 thick). */
    private static final double MODEL_THICKNESS = 1.0 / 16.0;
    /** Consecutive parts are at most this fraction of a part's size apart: they always overlap, no gap. */
    static final double MAX_STEP = 0.8;
    /** How far a part may drift from its height before the next tick puts it back. */
    private static final double ALIGN_TOLERANCE = 0.01;

    /** One solid part: a small invisible Shulker riding its own invisible display, so it stays at any height. */
    record Part(BlockDisplay mount, Shulker shulker, double wantY) {}

    /** A part's spot, as an offset from the sword's centre. */
    record Spot(double dx, double dz) {}

    /** One parked sword. */
    record Parked(UUID owner, ItemStack sword, Runnable removeEntities, BooleanSupplier intact, List<Part> parts) {}

    private final NamespacedKey ownerKey;
    private final NamespacedKey savedKey;
    private final Map<UUID, Parked> parked = new HashMap<>();

    ParkedSwords(Plugin plugin) {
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

    /** The y a part is placed at so its top is at {@code surfaceY} (a Shulker is {@code size} tall after scaling). */
    static double partY(double surfaceY, double size) {
        return surfaceY - size;
    }

    /** The length of the flat sword: the diagonal of its square sprite, scaled. */
    static double swordLength(double scale) {
        return scale * Math.sqrt(2.0);
    }

    /**
     * The spots of the parts along the blade ({@code angle} = the blade's direction in the x/z plane, as the display
     * is turned). They cover the whole {@code length} from tip to end of the handle, evenly spaced, each at most
     * {@link #MAX_STEP} of {@code size} from the next, so squares of that size overlap for any angle.
     */
    static List<Spot> row(double angle, double length, double size) {
        double span = Math.max(0, length - size);
        int count = span <= 0 ? 1 : (int) Math.ceil(span / (size * MAX_STEP)) + 1;
        double step = count == 1 ? 0 : span / (count - 1);
        List<Spot> spots = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double along = count == 1 ? 0 : -span / 2.0 + i * step;
            spots.add(new Spot(Math.cos(angle) * along, Math.sin(angle) * along));
        }
        return spots;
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

    /** The owner of a parked sword's part, or null when the entity is not one. */
    @Nullable UUID ownerOfPart(Entity entity) {
        String text = entity.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        return text == null ? null : UUID.fromString(text);
    }

    /**
     * Spawns the solid parts first (so the player never falls through), then parks the display: it leaves the player,
     * lies at {@code surfaceY} with the direction it had ({@code angle}). The sword is saved in the owner's data.
     */
    Parked park(
            Player owner,
            ItemStack sword,
            ItemDisplay display,
            Location feet,
            double gap,
            double scale,
            double angle,
            double partSize) {
        World world = feet.getWorld();
        double surface = surfaceY(feet.getY(), gap);
        List<Part> parts = new ArrayList<>();
        for (Spot spot : row(angle, swordLength(scale), partSize)) {
            parts.add(spawnPart(world, feet.getX() + spot.dx(), feet.getZ() + spot.dz(), surface, partSize, owner));
        }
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
                    parts.forEach(part -> {
                        part.shulker().remove();
                        part.mount().remove();
                    });
                },
                () -> display.isValid()
                        && parts.stream().allMatch(part -> part.shulker().isValid() && part.mount().isValid()),
                List.copyOf(parts));
        parked.put(owner.getUniqueId(), entry);
        return entry;
    }

    /** One part: an invisible display at the height, with an invisible small Shulker riding it. */
    private Part spawnPart(World world, double x, double z, double surface, double size, Player owner) {
        double y = partY(surface, size);
        Location at = new Location(world, x, y, z);
        BlockDisplay mount = world.spawn(at, BlockDisplay.class, shown -> shown.setPersistent(false));
        Shulker shulker = world.spawn(at, Shulker.class, shell -> {
            // Everything is set before it is added to the world: it never flashes, no AI ever runs.
            shell.setInvisible(true);
            shell.setAI(false);
            shell.setSilent(true);
            shell.setInvulnerable(true);
            shell.setGravity(false);
            shell.setPersistent(false);
            shell.setRemoveWhenFarAway(false);
            shell.setLootTable(null);
            shell.setPeek(0);
            AttributeInstance scale = shell.getAttribute(Attribute.SCALE);
            if (scale != null) {
                scale.setBaseValue(size);
            }
            IgnoredMobs.mark(shell);
            shell.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING, owner.getUniqueId().toString());
        });
        mount.addPassenger(shulker);
        return new Part(mount, shulker, y);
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

    /** True while every entity of the parked sword is still there. */
    static boolean intact(Parked entry) {
        return entry.intact().getAsBoolean();
    }

    /**
     * Keeps every part at the height of the surface: a mounted Shulker sits at an offset from its display, so if it is
     * off (or nudged) its display is moved by the difference. Cheap: one height check per part.
     */
    static void align(Parked entry) {
        for (Part part : entry.parts()) {
            double off = part.shulker().getY() - part.wantY();
            if (Math.abs(off) > ALIGN_TOLERANCE) {
                Location mount = part.mount().getLocation();
                mount.setY(mount.getY() - off);
                part.mount().teleport(mount);
            }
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
        Parked entry = new Parked(owner, sword, removeEntities, intact, List.of());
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
}

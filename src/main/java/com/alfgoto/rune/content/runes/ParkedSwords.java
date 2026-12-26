package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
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
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The parked Flying Sword (docs/jobs/combat-archery.md): where the sword stays when the flight ends. It leaves the
 * air under the player's feet (the sword itself stays in the inventory): the big {@link ItemDisplay} shows it, and a <b>row of small
 * invisible Shulkers</b> along the blade is the solid part. Each Shulker rides its own invisible display, so it keeps
 * any height (a free Shulker snaps to the block grid). The Shulkers are tagged ({@link IgnoredMobs}): no Rune
 * targets, buffs or counts them. The owner ends it with a click on any part.
 *
 * <p>The sword never leaves the inventory, so nothing can be lost or doubled. All entities are not persistent; if one
 * is gone, the parked state ends at once.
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
    record Parked(UUID owner, Runnable removeEntities, BooleanSupplier intact, List<Part> parts) {}

    private final NamespacedKey ownerKey;
    private final Map<UUID, Parked> parked = new HashMap<>();

    ParkedSwords(Plugin plugin) {
        this.ownerKey = new NamespacedKey(plugin, "parked_sword_owner");
    }

    // ---- pure maths (tested without a server) ----

    /** The y of the sword's top surface: {@code gap} below the feet. */
    static double surfaceY(double feetY, double gap) {
        return feetY - gap;
    }

    /** Where the top surface of a sword parked at {@code feet} is: the orbit turns around this point. */
    static Location surfaceLocation(Location feet, double gap) {
        return new Location(feet.getWorld(), feet.getX(), surfaceY(feet.getY(), gap), feet.getZ());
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
     * lies at {@code surfaceY} with the direction it had ({@code angle}).
     */
    Parked park(
            Player owner,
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
        Parked entry = new Parked(
                owner.getUniqueId(),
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

    /** Removes the parked sword's entities and forgets it. False when nothing was parked. */
    boolean remove(UUID owner) {
        Parked entry = parked.remove(owner);
        if (entry == null) {
            return false;
        }
        entry.removeEntities().run();
        return true;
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

    /** Parks a sword with no entities (tests, or an owner whose entities are gone). */
    Parked adopt(UUID owner, Runnable removeEntities, BooleanSupplier intact) {
        Parked entry = new Parked(owner, removeEntities, intact, List.of());
        parked.put(owner, entry);
        return entry;
    }

    /** Every owner with a parked sword (a copy, safe to loop while removing). */
    List<UUID> owners() {
        return List.copyOf(parked.keySet());
    }
}

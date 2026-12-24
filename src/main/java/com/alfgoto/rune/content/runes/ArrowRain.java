package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.weapons.HomingListener;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntPredicate;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * One volley of Arrow Rain (docs/jobs/combat-archery.md, Q15 / Q16): where it is aimed, how many arrows, where they
 * start, and the volley itself. The weapon is a {@link WeaponCopy}, so the arrows carry the bow's effects. A bow with
 * the Laser Rune (and a wand, which has no arrows) rains beams instead. The rain hurts every mob, like a laser.
 *
 * <p>Every mob in the circle takes at least one hit per volley: the arrows are aimed at the mobs first, and when the
 * volley lands ({@link #land}) each mob that nothing hurt takes one hit of the copy.
 */
final class ArrowRain implements Listener {

    private static final Vector DOWN = new Vector(0, -1, 0);
    /** How fat the aim ray is for mobs, in blocks. */
    private static final double AIM_SIZE = 0.3;
    /** Aiming at a wall or a ceiling: how far down the ground is searched. */
    private static final double GROUND_SEARCH = 32;
    /** Each spread arrow starts at most this far (on each axis) from its block of the circle. */
    private static final double JITTER = 0.3;

    /** Numbers of config {@code runes.arrow_rain}. */
    record Settings(int arrowsPerRadius, int height, double arrowSpeed) {}

    /** A volley that was shot: its arrows (none for beams) and the mobs they or the beams have hurt so far. */
    record Volley(
            Player player, WeaponCopy copy, Location center, int radius, List<AbstractArrow> arrows, Set<UUID> hit) {}

    private final Settings settings;
    private final WeaponCopies copies;
    private final ShotWeapon shots;
    private final LaserShot laser;
    private final @Nullable ItemRegistry items;
    private final HomingListener homing;
    private final Random random = new Random();
    /** Arrows in the air, by id: the hit mobs of their volley. */
    private final Map<UUID, Set<UUID>> arrowHits = new HashMap<>();
    /** The hit mobs of the volley whose beams are firing right now, or null. */
    private @Nullable Set<UUID> beamHits;

    ArrowRain(
            Settings settings,
            WeaponCopies copies,
            ShotWeapon shots,
            LaserShot laser,
            @Nullable ItemRegistry items,
            HomingListener homing) {
        this.settings = settings;
        this.copies = copies;
        this.shots = shots;
        this.laser = laser;
        this.items = items;
        this.homing = homing;
    }

    /**
     * The centre of the circle for what the player looks at (a block or a mob within {@code range}), or null
     * when there is nothing there (the sky, or too far).
     */
    static @Nullable Location aim(Player player, double range) {
        Location eye = player.getEyeLocation();
        World world = eye.getWorld();
        RayTraceResult hit = world.rayTrace(
                eye,
                eye.getDirection(),
                range,
                FluidCollisionMode.NEVER,
                true,
                AIM_SIZE,
                entity -> LaserShot.isTarget(entity) && !entity.isDead());
        if (hit == null) {
            return null;
        }
        if (hit.getHitEntity() != null) {
            return hit.getHitEntity().getLocation();
        }
        Location at = hit.getHitPosition().toLocation(world);
        BlockFace face = hit.getHitBlockFace();
        if (face == null || face == BlockFace.UP) {
            return at;
        }
        // A wall or a ceiling: step out of the block, then take the ground below.
        at.add(face.getDirection().multiply(0.5));
        RayTraceResult ground = world.rayTraceBlocks(at, DOWN, GROUND_SEARCH, FluidCollisionMode.NEVER, true);
        return ground == null ? at : ground.getHitPosition().toLocation(world);
    }

    /** Arrows of one volley: radius x {@code perRadius}, plus Multishot's extra ones. */
    static int arrows(int radius, int perRadius, int extra) {
        return radius * perRadius + extra;
    }

    /**
     * The height (block y) where an arrow of a column starts: {@code height} blocks above {@code base}, lower under a
     * ceiling. A column that starts in the ground (a slope) is first climbed out of. Empty when it is all solid.
     */
    static OptionalInt freeY(IntPredicate solid, int base, int height) {
        int top = base + height;
        int y = base;
        while (y <= top && solid.test(y)) {
            y++;
        }
        if (y > top) {
            return OptionalInt.empty();
        }
        while (y < top && !solid.test(y + 1)) {
            y++;
        }
        return OptionalInt.of(y);
    }

    /**
     * Whether the rain can fall on a mob whose feet are in block {@code feet} of a column: not lower than
     * {@code height} under {@code base}, not above where the rain of the column starts ({@link #freeY}: under a
     * ceiling), and nothing solid between the two (a cave below the ground is not reached).
     */
    static boolean reaches(IntPredicate solid, int feet, int base, int height) {
        OptionalInt start = freeY(solid, base, height);
        if (start.isEmpty() || feet < base - height || feet > start.getAsInt()) {
            return false;
        }
        // The mob's own block is not checked: it may stand on a slab there.
        for (int y = feet + 1; y <= start.getAsInt(); y++) {
            if (solid.test(y)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Where the {@code count} arrows start: first one above each of the {@code aims} (the mobs, at random when there
     * are more mobs than arrows), the rest spread over the blocks of the circle (each block once before any is used
     * again), inside {@code radius} of {@code center}.
     */
    static List<Location> dropPoints(
            Location center, int radius, int count, int height, List<Location> aims, Random random) {
        List<Shapes.Offset> offsets = new ArrayList<>(Shapes.disc(radius, Shapes.NO_CAP));
        Collections.shuffle(offsets, random);
        List<Location> mobs = new ArrayList<>(aims);
        Collections.shuffle(mobs, random);
        List<Location> points = new ArrayList<>(count);
        for (Location mob : mobs.subList(0, Math.min(count, mobs.size()))) {
            points.add(dropPoint(center, mob.getX(), mob.getZ(), height));
        }
        for (int i = 0; points.size() < count; i++) {
            Shapes.Offset offset = offsets.get(i % offsets.size());
            double x = offset.x() + (random.nextDouble() * 2 - 1) * JITTER;
            double z = offset.z() + (random.nextDouble() * 2 - 1) * JITTER;
            double distance = Math.hypot(x, z);
            if (distance > radius) {
                x *= radius / distance;
                z *= radius / distance;
            }
            points.add(dropPoint(center, center.getX() + x, center.getZ() + z, height));
        }
        return points;
    }

    private static Location dropPoint(Location center, double x, double z, int height) {
        World world = center.getWorld();
        int base = center.getBlockY();
        OptionalInt y = freeY(solidColumn(world, x, z), base, height);
        if (y.isEmpty()) {
            // Inside a hill or a wall: this arrow starts above the centre instead.
            x = center.getX();
            z = center.getZ();
            y = freeY(solidColumn(world, x, z), base, height);
        }
        return new Location(world, x, y.orElse(base) + 0.5, z);
    }

    private static IntPredicate solidColumn(World world, double x, double z) {
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        return y -> world.getBlockAt(blockX, y, blockZ).getType().isSolid();
    }

    /** The mobs in the circle the rain can fall on. */
    private List<Mob> mobsInCircle(Location center, int radius) {
        double reach = settings.height() + 1.0;
        // A block wider than the circle: a mob right on the edge must be found; the distance check below decides.
        return center.getWorld().getNearbyEntities(center, radius + 1, reach, radius + 1, LaserShot::isTarget).stream()
                .map(entity -> (Mob) entity)
                .filter(mob -> !mob.isDead())
                .filter(mob -> {
                    Location at = mob.getLocation();
                    return Math.hypot(at.getX() - center.getX(), at.getZ() - center.getZ()) <= radius
                            && reaches(
                                    solidColumn(center.getWorld(), at.getX(), at.getZ()),
                                    at.getBlockY(),
                                    center.getBlockY(),
                                    settings.height());
                })
                .toList();
    }

    /** True when the copy rains beams: a bow with the Laser Rune, or a wand (it shoots no arrows). */
    static boolean beams(WeaponCopy copy) {
        Material type = copy.weapon().getType();
        return (type != Material.BOW && type != Material.CROSSBOW)
                || Stacking.total(LaserRuneModule.ID, copy.sources()) > 0;
    }

    /** The preset of a beam: the Epic colour of the Laser Rune; a wand keeps the colour of its Rarity. */
    private String beamPreset(WeaponCopy copy) {
        String preset = ArrowRainModule.ID + "_beam";
        if (items == null || copy.weapon().getType() != Material.BLAZE_ROD) {
            return preset;
        }
        return items.of(copy.weapon()).map(item -> preset + "_" + item.rarity().id()).orElse(preset);
    }

    /** The whole volley, at once: one arrow (or beam) from the sky per drop point. Call {@link #land} after it. */
    Volley volley(Player player, WeaponCopy copy, Location center, int radius) {
        EffectUsedEvent.fire(player, ArrowRainModule.VOLLEY_ID, center, List.of(), radius);
        int count = arrows(radius, settings.arrowsPerRadius(), Multishot.extra(copy.sources()));
        List<Location> mobs = mobsInCircle(center, radius).stream().map(Mob::getLocation).toList();
        List<Location> points = dropPoints(center, radius, count, settings.height(), mobs, random);
        WeaponCopy rainCopy = copy.againstAllMobs();
        List<AbstractArrow> arrows = new ArrayList<>(points.size());
        Volley volley = new Volley(player, rainCopy, center, radius, arrows, new HashSet<>());
        if (beams(rainCopy)) {
            rainBeams(volley, points);
            return volley;
        }
        for (Location point : points) {
            Arrow arrow = copies.shoot(rainCopy, player, point, DOWN, shots, settings.arrowSpeed());
            arrow.setPersistent(false);
            arrows.add(arrow);
            arrowHits.put(arrow.getUniqueId(), volley.hit());
        }
        homing.track(player, arrows, copy.sources());
        return volley;
    }

    /** The volley has landed: every mob in the circle that nothing hurt yet takes one hit of the copy. */
    void land(Volley volley) {
        volley.arrows().forEach(arrow -> arrowHits.remove(arrow.getUniqueId()));
        if (!volley.player().isOnline()) {
            return;
        }
        for (Mob mob : mobsInCircle(volley.center(), volley.radius())) {
            if (!volley.hit().contains(mob.getUniqueId())) {
                copies.strike(volley.copy(), volley.player(), mob);
            }
        }
    }

    /** Remembers who a volley hurt. A hit the mob resisted fires no event, so it does not count. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        Set<UUID> hit = beamHits != null ? beamHits : arrowHits.get(event.getDamager().getUniqueId());
        if (hit != null) {
            hit.add(event.getEntity().getUniqueId());
        }
    }

    private void rainBeams(Volley volley, List<Location> points) {
        String preset = beamPreset(volley.copy());
        // Long enough to reach ground lower than the centre.
        double range = settings.height() * 2.0;
        beamHits = volley.hit();
        try {
            for (Location point : points) {
                Location muzzle = point.clone().setDirection(DOWN);
                copies.beam(volley.copy(), volley.player(), muzzle, laser, preset, range, false);
            }
        } finally {
            beamHits = null;
        }
    }
}

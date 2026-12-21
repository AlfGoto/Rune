package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.weapons.Homing;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalInt;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.IntPredicate;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * One volley of Arrow Rain (docs/jobs/combat-archery.md, Q15 / Q16): where it is aimed, how many arrows, where they
 * start, and the volley itself. The weapon is a {@link WeaponCopy}, so the arrows carry the bow's effects. A bow with
 * the Laser Rune (and a wand, which has no arrows) rains beams instead.
 */
final class ArrowRain {

    private static final Vector DOWN = new Vector(0, -1, 0);
    /** How fat the aim ray is for mobs, in blocks. */
    private static final double AIM_SIZE = 0.3;
    /** Aiming at a wall or a ceiling: how far down the ground is searched. */
    private static final double GROUND_SEARCH = 32;
    /** Each arrow starts at most this far (on each axis) from its block of the circle. */
    private static final double JITTER = 0.3;

    /** Numbers of config {@code runes.arrow_rain}. */
    record Settings(int arrowsPerRadius, int height, double arrowSpeed) {}

    private final Settings settings;
    private final WeaponCopies copies;
    private final ShotWeapon shots;
    private final LaserShot laser;
    private final @Nullable ItemRegistry items;
    private final BiConsumer<Player, List<AbstractArrow>> homing;
    private final Random random = new Random();

    /** {@code homing} makes the arrows of a bow with Homing bend to their targets. */
    ArrowRain(
            Settings settings,
            WeaponCopies copies,
            ShotWeapon shots,
            LaserShot laser,
            @Nullable ItemRegistry items,
            BiConsumer<Player, List<AbstractArrow>> homing) {
        this.settings = settings;
        this.copies = copies;
        this.shots = shots;
        this.laser = laser;
        this.items = items;
        this.homing = homing;
    }

    /**
     * The centre of the circle for what the player looks at (a block or a hostile mob within {@code range}), or null
     * when there is nothing there (the sky, or too far).
     */
    static @Nullable Location aim(Player player, double range) {
        Location eye = player.getEyeLocation();
        World world = eye.getWorld();
        RayTraceResult hit = world.rayTrace(
                eye, eye.getDirection(), range, FluidCollisionMode.NEVER, true, AIM_SIZE, ZapTargets::isTarget);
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
     * Where the {@code count} arrows start: spread over the blocks of the circle (each block once before any is used
     * again), inside {@code radius} of {@code center}.
     */
    static List<Location> dropPoints(Location center, int radius, int count, int height, Random random) {
        List<Shapes.Offset> offsets = new ArrayList<>(Shapes.disc(radius, Shapes.NO_CAP));
        Collections.shuffle(offsets, random);
        List<Location> points = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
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

    /** The whole volley, at once: one arrow (or beam) from the sky per drop point. Returns the arrows shot. */
    List<AbstractArrow> volley(Player player, WeaponCopy copy, Location center, int radius) {
        EffectUsedEvent.fire(player, ArrowRainModule.VOLLEY_ID, center, List.of(), radius);
        int count = arrows(radius, settings.arrowsPerRadius(), Multishot.extra(copy.sources()));
        List<Location> points = dropPoints(center, radius, count, settings.height(), random);
        if (beams(copy)) {
            rainBeams(player, copy, points);
            return List.of();
        }
        List<AbstractArrow> arrows = new ArrayList<>(points.size());
        for (Location point : points) {
            Arrow arrow = copies.shoot(copy, player, point, DOWN, shots, settings.arrowSpeed());
            arrow.setPersistent(false);
            arrows.add(arrow);
        }
        if (Homing.active(copy.sources())) {
            homing.accept(player, arrows);
        }
        return arrows;
    }

    private void rainBeams(Player player, WeaponCopy copy, List<Location> points) {
        String preset = beamPreset(copy);
        // Long enough to reach ground lower than the centre.
        double range = settings.height() * 2.0;
        copies.during(copy, () -> {
            for (Location point : points) {
                Location from = point.clone().setDirection(DOWN);
                laser.fireFrom(player, preset, from, range, copy.hitDamage(), ZapTargets::isTarget);
            }
        });
    }
}

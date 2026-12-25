package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The orbiting swords of Blade Orbit (docs/jobs/combat-archery.md, Q11/Q12/Q29/Q45), for <b>any</b> weapon copy: the
 * player, a sword turret, the Allay Squire. Each carrier has its own orbit under its own key; {@link #update} is called
 * once per tick per carrier, moves the item displays (everyone sees them) and hits every hostile mob a sword touches
 * with the weapon copy ({@link WeaponCopies#hit}), <b>once per interval per sword per mob</b> ({@link HitGate}).
 *
 * <p>The numbers come from the Blade Orbit Rune config ({@link Settings}).
 */
public final class BladeOrbits {

    /** The effect id of the Rune: its total on the copy's sources is the number of swords. */
    public static final String EFFECT = "blade_orbit";
    /** Max Rank of the Rune = the most swords. */
    public static final int MAX_RANK = 8;

    /** The numbers of an orbit (config {@code runes.blade_orbit}). */
    public record Settings(
            double radius, double height, double degreesPerTick, double hitRadius, int hitIntervalTicks, float scale) {}

    /** The swords of one carrier: their displays and the turning angle. */
    private static final class Orbit {
        final List<ItemDisplay> swords = new ArrayList<>();
        double angle;
    }

    private final Map<UUID, Orbit> orbits = new HashMap<>();
    private final HitGate gate = new HitGate();
    private final WeaponCopies copies;
    private final Settings settings;
    private long tick;
    private long lastBeat = -1;

    public BladeOrbits(WeaponCopies copies, Settings settings) {
        this.copies = copies;
        this.settings = settings;
    }

    /** How many swords a copy carries (its Blade Orbit Rank, never above the Max Rank). */
    public static int countOf(WeaponCopy copy) {
        return (int) Math.min(MAX_RANK, Stacking.total(EFFECT, copy.sources()));
    }

    /** How high above its center the swords turn. */
    public double height() {
        return settings.height();
    }

    /** A stable key for the orbit of a named carrier of a player (for example their Allay Squire). */
    public static UUID key(UUID owner, String carrier) {
        return UUID.nameUUIDFromBytes((owner + ":" + carrier).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * One tick for one carrier: builds, moves and hits with {@code count} swords around {@code center}; removes the
     * swords when {@code count} is 0 or less.
     */
    public void update(UUID key, Player owner, WeaponCopy copy, int count, Location center) {
        run(key, owner.isDead(), copy.weapon(), count, center, new Strikes() {
            @Override
            public List<LivingEntity> near(Location at, double radius) {
                return ZapTargets.hostilesNear(at, radius, Integer.MAX_VALUE);
            }

            @Override
            public void hit(LivingEntity target) {
                copies.hit(copy, owner, target);
            }
        });
    }

    /**
     * One tick for a hostile mob that carries swords (a Rune Bearer): the same orbit, but the swords only hurt
     * <b>players</b> (Survival or Adventure), for {@code damage} each hit. Removed when the mob is dead or invalid.
     */
    public void updateAgainstPlayers(UUID key, Mob owner, ItemStack weapon, int count, double damage) {
        run(key, !owner.isValid() || owner.isDead(), weapon, count, owner.getLocation(), new Strikes() {
            @Override
            public List<LivingEntity> near(Location at, double radius) {
                return at.getWorld().getNearbyPlayers(at, radius).stream()
                        .filter(p -> !p.isDead()
                                && (p.getGameMode() == GameMode.SURVIVAL
                                        || p.getGameMode() == GameMode.ADVENTURE))
                        .map(p -> (LivingEntity) p)
                        .toList();
            }

            @Override
            public void hit(LivingEntity target) {
                target.damage(
                        damage,
                        DamageSource.builder(DamageType.MOB_ATTACK)
                                .withCausingEntity(owner)
                                .withDirectEntity(owner)
                                .build());
            }
        });
    }

    /** What the swords touch and what a touch does: the only part that differs between a player and a Bearer. */
    private interface Strikes {
        List<LivingEntity> near(Location at, double radius);

        void hit(LivingEntity target);
    }

    private void run(UUID key, boolean ownerGone, ItemStack weapon, int count, Location center, Strikes strikes) {
        // Every carrier calls this once per tick: the first call of a tick advances the shared clock.
        long now = center.getWorld().getGameTime();
        if (now != lastBeat) {
            lastBeat = now;
            tick++;
            gate.prune(tick, settings.hitIntervalTicks());
        }
        if (count <= 0 || ownerGone) {
            remove(key);
            return;
        }
        Orbit orbit = orbits.computeIfAbsent(key, id -> new Orbit());
        var type = weapon.getType();
        boolean rebuild = orbit.swords.size() != count
                || orbit.swords.stream().anyMatch(d -> !d.isValid()
                        || d.getItemStack().getType() != type
                        || !d.getWorld().equals(center.getWorld()));
        if (rebuild) {
            orbit.swords.forEach(ItemDisplay::remove);
            orbit.swords.clear();
            for (int i = 0; i < count; i++) {
                orbit.swords.add(spawn(center, weapon));
            }
        }
        orbit.angle = (orbit.angle + settings.degreesPerTick()) % 360.0;
        for (int i = 0; i < count; i++) {
            double angle = Math.toRadians(orbit.angle) + swordOffset(i, count);
            ItemDisplay sword = orbit.swords.get(i);
            Location at = center.clone().add(
                    settings.radius() * Math.cos(angle), settings.height(), settings.radius() * Math.sin(angle));
            at.setYaw(0);
            at.setPitch(0);
            sword.teleport(at);
            sword.setTransformation(transformation(angle, settings.scale()));
            hitAround(key, strikes, i, at);
        }
    }

    private ItemDisplay spawn(Location at, ItemStack weapon) {
        return at.getWorld().spawn(at, ItemDisplay.class, shown -> {
            shown.setPersistent(false);
            shown.setItemStack(weapon);
            shown.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            shown.setTeleportDuration(1);
            shown.setInterpolationDuration(1);
            shown.setInterpolationDelay(0);
        });
    }

    /** Hits every hostile mob this sword touches, once per interval per sword per mob. */
    private void hitAround(UUID key, Strikes strikes, int swordIndex, Location at) {
        double hitRadius = settings.hitRadius();
        // hostilesNear measures to the mob's feet: the sword floats {height} up, so measure to the body box instead.
        for (LivingEntity target : strikes.near(at, hitRadius + 2.5)) {
            if (touchDistanceSquared(at, target) > hitRadius * hitRadius) {
                continue;
            }
            if (!gate.tryHit(swordIndex, key, target.getUniqueId(), tick, settings.hitIntervalTicks())) {
                continue;
            }
            // Each sword has its own limit: the vanilla "recently hurt" time must not eat the other swords' hits.
            target.setNoDamageTicks(0);
            strikes.hit(target);
        }
    }

    /** Squared distance from the sword to the nearest point of the mob's body box (0 when inside it). */
    private static double touchDistanceSquared(Location at, LivingEntity target) {
        var box = target.getBoundingBox();
        double dx = Math.max(Math.max(box.getMinX() - at.getX(), 0), at.getX() - box.getMaxX());
        double dy = Math.max(Math.max(box.getMinY() - at.getY(), 0), at.getY() - box.getMaxY());
        double dz = Math.max(Math.max(box.getMinZ() - at.getZ(), 0), at.getZ() - box.getMaxZ());
        return dx * dx + dy * dy + dz * dz;
    }

    /** Removes the swords of one carrier (no-op when it has none). */
    public void remove(UUID key) {
        Orbit orbit = orbits.remove(key);
        if (orbit != null) {
            orbit.swords.forEach(ItemDisplay::remove);
        }
    }

    /** Removes every orbit (plugin stop). */
    public void clear() {
        List.copyOf(orbits.keySet()).forEach(this::remove);
        gate.clear();
    }

    /** Where sword {@code index} of {@code count} starts on the circle, in radians: evenly spaced. */
    public static double swordOffset(int index, int count) {
        return 2 * Math.PI * index / count;
    }

    /**
     * The sword lies flat, its blade pointing away from the center. The sprite's blade points up-right: turned 45°
     * about Z it points up, laid down (-90° about X) it points to -Z, and a turn about Y points it outward.
     */
    public static Transformation transformation(double angle, float scale) {
        float yaw = (float) (-angle - Math.PI / 2);
        Quaternionf rotation = new Quaternionf().rotateY(yaw).rotateX((float) -Math.PI / 2).rotateZ((float) Math.PI / 4);
        return new Transformation(new Vector3f(), rotation, new Vector3f(scale, scale, scale), new Quaternionf());
    }

    /** The hit limit: one hit per interval for each (sword, mob) pair of a carrier. Pure, so it is tested without a server. */
    static final class HitGate {

        private record Key(UUID carrier, int sword, UUID mob) {}

        private final Map<Key, Long> last = new HashMap<>();

        /** True (and remembered) when this sword may hit this mob at {@code now}; false inside the interval. */
        boolean tryHit(int sword, UUID carrier, UUID mob, long now, int intervalTicks) {
            Key key = new Key(carrier, sword, mob);
            Long before = last.get(key);
            if (before != null && now - before < intervalTicks) {
                return false;
            }
            last.put(key, now);
            return true;
        }

        /** Forgets the pairs whose interval is over, so the map stays small. */
        void prune(long now, int intervalTicks) {
            Iterator<Map.Entry<Key, Long>> it = last.entrySet().iterator();
            while (it.hasNext()) {
                if (now - it.next().getValue() >= intervalTicks) {
                    it.remove();
                }
            }
        }

        void clear() {
            last.clear();
        }
    }
}

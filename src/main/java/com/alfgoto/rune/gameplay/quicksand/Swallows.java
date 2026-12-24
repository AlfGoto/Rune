package com.alfgoto.rune.gameplay.quicksand;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.text.Text;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Boss;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.ElderGuardian;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.entity.Shulker;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Vex;
import org.bukkit.entity.Warden;
import org.bukkit.persistence.PersistentDataType;
import org.jspecify.annotations.Nullable;

/**
 * The ground swallows mobs and gives them back (Quicksand, docs/jobs/excavation/quicksand.md).
 *
 * <p>A swallowed mob is moved under the ground, without AI, and marked {@link IgnoredMobs}. Everything needed to
 * undo it is saved <b>on the mob</b>, so {@link #release} works after a plugin stop, a chunk unload or a crash. No
 * block of the world ever changes. {@link #tick} is one server beat for every circle and every mob.
 */
public final class Swallows {

    /** Effect id of the circle opening (the Rune id). */
    public static final String OPEN = "quicksand";
    /** The circle turns: fired while it is open. */
    public static final String SWIRL = "quicksand_swirl";
    /** A mob starts to sink. */
    public static final String SINK = "quicksand_sink";
    /** The bubble of dust above a mob under the ground. */
    public static final String UNDER = "quicksand_under";
    /** A mob comes back. */
    public static final String OUT = "quicksand_out";

    /** Ticks to sink, and also how long the circle catches mobs walking in. */
    static final int SINK_TICKS = 20;
    /** Ticks to climb out. */
    static final int CLIMB_TICKS = 10;
    /** The sand stays until the last mob that walked in has sunk. */
    static final int CIRCLE_TICKS = SINK_TICKS * 2;

    private static final NamespacedKey KEY = new NamespacedKey(Text.NAMESPACE, "swallowed");
    /** Blocks climbed at most to find a free spot, when a block was placed where the mob sank. */
    private static final int MAX_CLIMB = 32;

    private final SandShow sand;
    private final List<Circle> circles = new ArrayList<>();
    private final Map<UUID, Sunk> sunk = new HashMap<>();

    public Swallows(SandShow sand) {
        this.sand = sand;
    }

    /** The sand only players see; {@link #show} returns what turns and removes it. */
    @FunctionalInterface
    public interface SandShow {
        Shown show(Location center, int radius);

        /** A shown circle: {@code turn} animates it, {@code remove} takes it away. */
        interface Shown {
            void turn(int age);

            void remove();
        }
    }

    private static final class Circle {
        final Player owner;
        final Location center;
        final int radius;
        final int underTicks;
        final SandShow.Shown shown;
        int age;

        Circle(Player owner, Location center, int radius, int underTicks, SandShow.Shown shown) {
            this.owner = owner;
            this.center = center;
            this.radius = radius;
            this.underTicks = underTicks;
            this.shown = shown;
        }
    }

    private static final class Sunk {
        final Mob mob;
        final Player owner;
        final Saved saved;
        final double depth;
        final int underTicks;
        int age;

        Sunk(Mob mob, Player owner, Saved saved, int underTicks) {
            this.mob = mob;
            this.owner = owner;
            this.saved = saved;
            this.depth = mob.getHeight() + 0.3;
            this.underTicks = underTicks;
        }
    }

    /** What the mob was before it sank, stored on it as one string. */
    record Saved(double x, double y, double z, float yaw, float pitch, double health,
            boolean ai, boolean silent, boolean despawns) {

        String encode() {
            return x + ";" + y + ";" + z + ";" + yaw + ";" + pitch + ";" + health + ";" + ai + ";" + silent + ";"
                    + despawns;
        }

        static @Nullable Saved decode(String text) {
            String[] part = text.split(";");
            if (part.length != 9) {
                return null;
            }
            try {
                return new Saved(Double.parseDouble(part[0]), Double.parseDouble(part[1]),
                        Double.parseDouble(part[2]), Float.parseFloat(part[3]), Float.parseFloat(part[4]),
                        Double.parseDouble(part[5]), Boolean.parseBoolean(part[6]), Boolean.parseBoolean(part[7]),
                        Boolean.parseBoolean(part[8]));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }

    /** Opens a circle of quicksand: {@code center} is on top of the ground. */
    public void open(Player owner, Location center, int radius, int underTicks) {
        Circle circle = new Circle(owner, center.clone(), radius, underTicks, sand.show(center, radius));
        circles.add(circle);
        EffectUsedEvent.fire(owner, OPEN, center, List.of(), radius);
        catchMobs(circle);
    }

    /** True while {@code entity} is under the ground, sinking or climbing. */
    public static boolean isSwallowed(Entity entity) {
        return entity.getPersistentDataContainer().has(KEY, PersistentDataType.STRING);
    }

    /** A hostile mob standing on the ground: never a boss, a player, a pet, a flying or a swimming mob. */
    static boolean canSwallow(Entity entity) {
        if (!(entity instanceof Mob mob) || !(entity instanceof Enemy)) {
            return false;
        }
        if (entity instanceof Boss || entity instanceof Warden || entity instanceof ElderGuardian) {
            return false;
        }
        if (entity instanceof Ghast || entity instanceof Phantom || entity instanceof Vex || entity instanceof Shulker) {
            return false;
        }
        if (entity instanceof Tameable pet && pet.isTamed()) {
            return false;
        }
        return mob.isValid()
                && !mob.isDead()
                && !mob.isInvulnerable()
                && !IgnoredMobs.isIgnored(mob)
                && !mob.isLeashed()
                && !mob.isInsideVehicle()
                && mob.isOnGround()
                && !mob.isInWater()
                && !mob.isInLava();
    }

    /** One server tick: the circles turn and catch, the mobs sink, wait and climb. */
    public void tick() {
        for (Circle circle : List.copyOf(circles)) {
            circle.age++;
            if (circle.age >= CIRCLE_TICKS) {
                circle.shown.remove();
                circles.remove(circle);
                continue;
            }
            circle.shown.turn(circle.age);
            if (circle.age % 4 == 0) {
                fire(circle.owner, SWIRL, circle.center, circle.radius);
            }
            if (circle.age <= SINK_TICKS && circle.age % 2 == 0) {
                catchMobs(circle);
            }
        }
        for (Sunk one : List.copyOf(sunk.values())) {
            beat(one);
        }
    }

    private void catchMobs(Circle circle) {
        double reach = circle.radius + 0.5;
        for (Entity near : circle.center.getWorld().getNearbyEntities(circle.center, reach, 2, reach)) {
            Location at = near.getLocation();
            double dx = at.getX() - circle.center.getX();
            double dz = at.getZ() - circle.center.getZ();
            if (dx * dx + dz * dz <= reach * reach && canSwallow(near)) {
                swallow((Mob) near, circle.owner, circle.underTicks);
            }
        }
    }

    private void swallow(Mob mob, Player owner, int underTicks) {
        Location at = mob.getLocation();
        Saved saved = new Saved(at.getX(), at.getY(), at.getZ(), at.getYaw(), at.getPitch(), mob.getHealth(),
                mob.hasAI(), mob.isSilent(), mob.getRemoveWhenFarAway());
        // Saved first: from here on, whatever happens, the mob can be given back.
        mob.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, saved.encode());
        IgnoredMobs.mark(mob);
        // A rider (spider jockey) stays up; it sinks on its own if it lands in the circle.
        mob.getPassengers().stream().filter(LivingEntity.class::isInstance).toList().forEach(mob::removePassenger);
        mob.setTarget(null);
        mob.setAI(false);
        mob.setSilent(true);
        mob.setRemoveWhenFarAway(false);
        mob.setFireTicks(0);
        if (mob instanceof Creeper creeper) {
            creeper.setIgnited(false);
            creeper.setFuseTicks(0);
        }
        sunk.put(mob.getUniqueId(), new Sunk(mob, owner, saved, underTicks));
        fire(owner, SINK, at, 0);
    }

    private void beat(Sunk one) {
        Mob mob = one.mob;
        if (mob.isDead() || !mob.isValid()) {
            // Dead (/kill) or unloaded: the saved data is undone when it loads again.
            sunk.remove(mob.getUniqueId());
            return;
        }
        one.age++;
        int up = SINK_TICKS + one.underTicks;
        if (one.age <= SINK_TICKS) {
            move(one, one.depth * one.age / SINK_TICKS);
            if (one.age == SINK_TICKS) {
                mob.setVisibleByDefault(false);
            }
        } else if (one.age < up) {
            if (one.age % 10 == 0) {
                fire(one.owner, UNDER, surface(mob, one.saved), 0);
            }
        } else if (one.age < up + CLIMB_TICKS) {
            if (one.age == up) {
                mob.setVisibleByDefault(true);
                fire(one.owner, OUT, surface(mob, one.saved), 0);
            }
            move(one, one.depth * (up + CLIMB_TICKS - one.age) / CLIMB_TICKS);
        } else {
            release(mob);
        }
    }

    private static Location surface(Mob mob, Saved saved) {
        return new Location(mob.getWorld(), saved.x(), saved.y(), saved.z(), saved.yaw(), saved.pitch());
    }

    private static void move(Sunk one, double below) {
        teleport(one.mob, surface(one.mob, one.saved).subtract(0, below, 0));
    }

    private static boolean teleport(Mob mob, Location to) {
        if (mob.teleport(to)) {
            return true;
        }
        // Something riding it (a health bar) can refuse the move: it gets off.
        mob.eject();
        return mob.teleport(to);
    }

    /**
     * Gives a swallowed mob back now, on the ground, as it was. Does nothing for any other entity. Works from the
     * data saved on the mob alone (after a crash). If the teleport is refused, the data stays and it is tried again.
     */
    public void release(Entity entity) {
        if (!(entity instanceof Mob mob)) {
            return;
        }
        String text = mob.getPersistentDataContainer().get(KEY, PersistentDataType.STRING);
        if (text == null) {
            sunk.remove(mob.getUniqueId());
            return;
        }
        Saved saved = Saved.decode(text);
        if (saved != null && !teleport(mob, freeSpot(surface(mob, saved), mob.getHeight()))) {
            return;
        }
        sunk.remove(mob.getUniqueId());
        mob.setAI(saved == null || saved.ai());
        mob.setSilent(saved != null && saved.silent());
        mob.setRemoveWhenFarAway(saved == null || saved.despawns());
        mob.setVisibleByDefault(true);
        mob.setFallDistance(0);
        mob.setFireTicks(0);
        if (saved != null && !mob.isDead() && saved.health() > 0) {
            var max = mob.getAttribute(Attribute.MAX_HEALTH);
            mob.setHealth(max == null ? saved.health() : Math.min(saved.health(), max.getValue()));
        }
        mob.getPersistentDataContainer().remove(KEY);
        IgnoredMobs.unmark(mob);
    }

    /** {@code at}, or the first spot above it where the mob is not inside a full block. */
    private static Location freeSpot(Location at, double height) {
        Location spot = at.clone();
        for (int i = 0; i < MAX_CLIMB; i++) {
            if (!spot.clone().add(0, 0.5, 0).getBlock().getType().isOccluding()
                    && !spot.clone().add(0, height - 0.1, 0).getBlock().getType().isOccluding()) {
                return spot;
            }
            spot.setY(spot.getBlockY() + 1);
        }
        return at;
    }

    /** The mob died: nothing to give back. */
    void forget(Entity entity) {
        sunk.remove(entity.getUniqueId());
    }

    /** Plugin stop: every mob comes back, every circle goes. */
    public void releaseAll() {
        circles.forEach(circle -> circle.shown.remove());
        circles.clear();
        List.copyOf(sunk.values()).forEach(one -> release(one.mob));
        sunk.clear();
    }

    private static void fire(Player owner, String id, Location at, double radius) {
        if (owner.isOnline()) {
            EffectUsedEvent.fire(owner, id, at, List.of(), radius);
        }
    }
}

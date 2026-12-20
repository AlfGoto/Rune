package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Blade Orbit (docs/jobs/combat-archery.md, Q11/Q12/Q29): Uncommon passive Rune, sword-like, Max Rank 8. While the
 * Rune sword is in the main hand, Rank copies of it circle the player, evenly spaced, each lying flat with the blade
 * pointing outward. A sword hits every hostile mob it touches with the weapon copy ({@link WeaponCopies}: damage,
 * Smite, Wither… as the player), <b>once per 0.5 s per sword per mob</b> ({@link HitGate}).
 *
 * <p>One {@link Heartbeat} beat per tick moves the item displays (everyone sees them) and checks the hits. Numbers:
 * config {@code runes.blade_orbit}.
 */
@AutoService(RuneModule.class)
public final class BladeOrbitModule implements RuneModule {

    static final String ID = "blade_orbit";
    static final int MAX_RANK = 8;

    /** The swords of one player: their displays, the copy they hit with, and the turning angle. */
    private static final class Orbit {
        final List<ItemDisplay> swords = new ArrayList<>();
        WeaponCopy copy;
        double angle;

        Orbit(WeaponCopy copy) {
            this.copy = copy;
        }
    }

    private final Map<UUID, Orbit> orbits = new HashMap<>();
    private final HitGate gate = new HitGate();
    private @Nullable WeaponCopies copies;
    private long tick;
    private long lastBeat = -1;
    private double radius;
    private double height;
    private double degreesPerTick;
    private double hitRadius;
    private int hitIntervalTicks;
    private float scale;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, HeartbeatModule.class, WeaponsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var radiusConfig = config.runeNumber(ID, "radius");
        var heightConfig = config.runeNumber(ID, "height");
        var speedConfig = config.runeNumber(ID, "degrees-per-tick");
        var hitRadiusConfig = config.runeNumber(ID, "hit-radius");
        var intervalConfig = config.runeNumber(ID, "hit-interval-seconds");
        var scaleConfig = config.runeNumber(ID, "scale");
        boolean registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.SWORD_LIKE))
                .valueIsRank(MAX_RANK)
                .require("radius", "height", "degrees-per-tick", "hit-radius", "hit-interval-seconds", "scale")
                .register()
                .isPresent();
        if (!registered) {
            return;
        }
        this.radius = radiusConfig.getAsDouble();
        this.height = heightConfig.getAsDouble();
        this.degreesPerTick = speedConfig.getAsDouble();
        this.hitRadius = hitRadiusConfig.getAsDouble();
        this.hitIntervalTicks = Math.max(1, (int) Math.round(intervalConfig.getAsDouble() * 20));
        this.scale = (float) scaleConfig.getAsDouble();
        this.copies = ctx.get(WeaponCopies.class);
        ctx.listen(new Ender());
        ctx.get(Heartbeat.class).every(1, (player, effects) -> {
            int count = (int) Math.min(MAX_RANK, Stacking.total(ID, effects.tool(player)));
            tick(player, count);
        });
    }

    @Override
    public void disable() {
        List.copyOf(orbits.keySet()).forEach(this::remove);
        gate.clear();
    }

    /** One tick for one player: build, move and hit, or remove the swords when the Rune is not in the hand. */
    private void tick(Player player, int count) {
        // The beat runs once per player per tick: the first call of a tick advances the shared clock.
        long now = player.getWorld().getGameTime();
        if (now != lastBeat) {
            lastBeat = now;
            tick++;
            gate.prune(tick, hitIntervalTicks);
        }
        if (count <= 0 || copies == null || player.isDead()) {
            remove(player.getUniqueId());
            return;
        }
        ItemStack held = player.getInventory().getItemInMainHand();
        WeaponCopy copy = copies.copyOf(player, held).filter(WeaponCopy::swordLike).orElse(null);
        if (copy == null) {
            remove(player.getUniqueId());
            return;
        }
        Orbit orbit = orbits.computeIfAbsent(player.getUniqueId(), id -> new Orbit(copy));
        orbit.copy = copy;
        boolean rebuild = orbit.swords.size() != count
                || orbit.swords.stream().anyMatch(d -> !d.isValid() || d.getItemStack().getType() != held.getType());
        if (rebuild) {
            orbit.swords.forEach(ItemDisplay::remove);
            orbit.swords.clear();
            for (int i = 0; i < count; i++) {
                orbit.swords.add(spawn(player, copy.weapon()));
            }
        }
        orbit.angle = (orbit.angle + degreesPerTick) % 360.0;
        Location center = player.getLocation();
        for (int i = 0; i < count; i++) {
            double angle = Math.toRadians(orbit.angle) + swordOffset(i, count);
            ItemDisplay sword = orbit.swords.get(i);
            Location at = center.clone().add(radius * Math.cos(angle), height, radius * Math.sin(angle));
            at.setYaw(0);
            at.setPitch(0);
            sword.teleport(at);
            sword.setTransformation(transformation(angle, scale));
            hitAround(player, orbit.copy, i, at);
        }
    }

    private ItemDisplay spawn(Player player, ItemStack weapon) {
        return player.getWorld().spawn(player.getLocation(), ItemDisplay.class, shown -> {
            shown.setPersistent(false);
            shown.setItemStack(weapon);
            shown.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            shown.setTeleportDuration(1);
            shown.setInterpolationDuration(1);
            shown.setInterpolationDelay(0);
        });
    }

    /** Hits every hostile mob this sword touches, once per interval per sword per mob. */
    private void hitAround(Player owner, WeaponCopy copy, int swordIndex, Location at) {
        // hostilesNear measures to the mob's feet: the sword floats {height} up, so measure to the body box instead.
        for (LivingEntity target : ZapTargets.hostilesNear(at, hitRadius + 2.5, Integer.MAX_VALUE)) {
            if (touchDistanceSquared(at, target) > hitRadius * hitRadius) {
                continue;
            }
            if (!gate.tryHit(swordIndex, owner.getUniqueId(), target.getUniqueId(), tick, hitIntervalTicks)) {
                continue;
            }
            // Each sword has its own limit: the vanilla "recently hurt" time must not eat the other swords' hits.
            target.setNoDamageTicks(0);
            copies.hit(copy, owner, target);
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

    private void remove(UUID id) {
        Orbit orbit = orbits.remove(id);
        if (orbit != null) {
            orbit.swords.forEach(ItemDisplay::remove);
        }
    }

    /** Where sword {@code index} of {@code count} starts on the circle, in radians: evenly spaced. */
    static double swordOffset(int index, int count) {
        return 2 * Math.PI * index / count;
    }

    /**
     * The sword lies flat, its blade pointing away from the player. The sprite's blade points up-right: turned 45°
     * about Z it points up, laid down (-90° about X) it points to -Z, and a turn about Y points it outward.
     */
    static Transformation transformation(double angle, float scale) {
        float yaw = (float) (-angle - Math.PI / 2);
        Quaternionf rotation = new Quaternionf().rotateY(yaw).rotateX((float) -Math.PI / 2).rotateZ((float) Math.PI / 4);
        return new Transformation(new Vector3f(), rotation, new Vector3f(scale, scale, scale), new Quaternionf());
    }

    /** The orbit goes with its owner: death, leaving, another world. */
    private final class Ender implements Listener {
        @EventHandler
        public void onDeath(PlayerDeathEvent event) {
            remove(event.getEntity().getUniqueId());
        }

        @EventHandler
        public void onQuit(PlayerQuitEvent event) {
            remove(event.getPlayer().getUniqueId());
        }

        @EventHandler
        public void onWorldChange(PlayerChangedWorldEvent event) {
            remove(event.getPlayer().getUniqueId());
        }
    }

    /** The hit limit: one hit per interval for each (sword, mob) pair. Pure, so it is tested without a server. */
    static final class HitGate {

        private record Key(UUID owner, int sword, UUID mob) {}

        private final Map<Key, Long> last = new HashMap<>();

        /** True (and remembered) when this sword may hit this mob at {@code now}; false inside the interval. */
        boolean tryHit(int sword, UUID owner, UUID mob, long now, int intervalTicks) {
            Key key = new Key(owner, sword, mob);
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

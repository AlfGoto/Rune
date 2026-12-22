package com.alfgoto.rune.gameplay.weapons;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Fire Aspect's fire (docs/jobs/combat-archery.md, "Decisions": Fire Aspect): the Rune and the Blaze Sword call
 * {@link #ignite}. The mob shows the vanilla fire and takes {@code perSecond} damage once a second while it lasts.
 * A new hit restarts the duration; fires never stack. <b>One loop for every burning mob</b>, started with the first
 * fire and stopped with the last.
 *
 * <p>The damage is vanilla fire damage ({@code ON_FIRE}, no damager): no knockback, fire-immune mobs take nothing, and
 * no effect that listens to hits reacts to it (damage % never multiplies it, it never lights itself again). The kill
 * still counts: the player is set as the killer and {@link #hurtingWeapon} gives the weapon that lit the fire.
 *
 * <p>While a mob burns from here, {@link FireAspectListener} cancels the vanilla fire damage (else it would add up).
 * Water and rain put the vanilla fire out, and then this fire ends too.
 */
public final class Burning {

    /** Effect id of the Fire Aspect Rune; its total is the fire damage per second. */
    public static final String FIRE_ASPECT = "fire_aspect";

    /** Ticks between two damages, and the age of the first one (after the hit's own hurt delay). */
    private static final int PERIOD_TICKS = 20;

    private static final int FIRST_TICK = 10;

    private final JavaPlugin plugin;
    private final int ticks;
    private final Map<UUID, Fire> fires = new HashMap<>();
    private Fire dealing;
    private BukkitTask loop;

    /** One burning mob. {@code age} drives the once-a-second beat and is kept by a new hit; {@code left} restarts. */
    private static final class Fire {
        private final LivingEntity mob;
        private UUID source;
        private ItemStack weapon;
        private double perSecond;
        private int left;
        private int age;

        private Fire(LivingEntity mob) {
            this.mob = mob;
        }
    }

    public Burning(JavaPlugin plugin, int seconds) {
        this.plugin = plugin;
        this.ticks = seconds * 20;
    }

    /**
     * Sets {@code mob} on fire: {@code perSecond} damage a second, as {@code source}, lit by {@code weapon}. A mob that
     * already burns restarts its duration and takes the numbers and the weapon of this newest hit.
     */
    public void ignite(LivingEntity mob, Player source, double perSecond, ItemStack weapon) {
        if (perSecond <= 0 || ticks <= 0 || mob.isDead() || mob.getHealth() <= 0 || mob instanceof Player) {
            return;
        }
        Fire fire = fires.computeIfAbsent(mob.getUniqueId(), id -> new Fire(mob));
        fire.source = source.getUniqueId();
        fire.weapon = weapon.clone();
        fire.perSecond = perSecond;
        fire.left = ticks;
        mob.setFireTicks(Math.max(mob.getFireTicks(), ticks));
        if (loop == null) {
            loop = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 1, 1);
        }
    }

    /** True while {@code mob} burns from {@link #ignite}. */
    public boolean isBurning(LivingEntity mob) {
        return fires.containsKey(mob.getUniqueId());
    }

    /** True while this fire is dealing its own damage to {@code mob}. */
    public boolean isDealing(LivingEntity mob) {
        return dealing != null && dealing.mob.getUniqueId().equals(mob.getUniqueId());
    }

    /**
     * The weapon that lit the fire hurting {@code mob} right now (only while the damage is dealt, and its player is
     * online), or null. The kill XP reads it: the fire's weapon decides the Job, not the item in the player's hand.
     */
    public ItemStack hurtingWeapon(LivingEntity mob) {
        return isDealing(mob) && Bukkit.getPlayer(dealing.source) != null ? dealing.weapon : null;
    }

    private void tick() {
        // A copy: a kill runs listeners that may light another mob.
        for (Fire fire : fires.values().toArray(Fire[]::new)) {
            LivingEntity mob = fire.mob;
            if (!mob.isValid() || mob.isDead() || mob.getFireTicks() <= 0) {
                fires.remove(mob.getUniqueId()); // gone, or the fire was put out (water, rain)
                continue;
            }
            fire.age++;
            fire.left--;
            if (fire.age % PERIOD_TICKS == FIRST_TICK) {
                deal(fire);
            }
            if (fire.left <= 0 || mob.isDead()) {
                fires.remove(mob.getUniqueId());
            }
        }
        if (fires.isEmpty()) {
            stop();
        }
    }

    /**
     * One second of damage. The mob's hurt delay is set aside and put back after: the fire is never swallowed by the
     * hit that lit it, and it never protects the mob from the next hit.
     */
    private void deal(Fire fire) {
        LivingEntity mob = fire.mob;
        Player source = Bukkit.getPlayer(fire.source);
        if (source != null) {
            mob.setKiller(source);
        }
        int noDamageTicks = mob.getNoDamageTicks();
        double lastDamage = mob.getLastDamage();
        mob.setNoDamageTicks(0);
        dealing = fire;
        try {
            mob.damage(fire.perSecond, DamageSource.builder(DamageType.ON_FIRE).build());
        } finally {
            dealing = null;
            mob.setNoDamageTicks(noDamageTicks);
            mob.setLastDamage(lastDamage);
        }
    }

    private void stop() {
        if (loop != null) {
            loop.cancel();
            loop = null;
        }
    }

    /** Stops everything (plugin disable). */
    public void clear() {
        stop();
        fires.clear();
    }
}

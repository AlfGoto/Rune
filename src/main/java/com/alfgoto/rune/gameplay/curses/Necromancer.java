package com.alfgoto.rune.gameplay.curses;

import com.alfgoto.rune.gameplay.combat.RisenMobs;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import org.bukkit.Location;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.jspecify.annotations.Nullable;

/**
 * The Necromancer curse (docs/cursed-runes.md, "Necromancer"): the state of the risen mobs. Who owns which mob, how
 * long it has left, the raise roll and the fight rules. Events and the Rune are in {@code NecromancerRuneModule}.
 */
public final class Necromancer {

    /** Beat length in ticks: time left goes down by this much each beat. */
    public static final int PERIOD_TICKS = 10;

    /** How far from its owner a risen mob looks for a fight. */
    public static final double SEARCH_RADIUS = 14;

    /** Numbers by Rank: each is {@code value + perRank x (rank - 1)}. */
    public record Numbers(
            double chance,
            double chancePerRank,
            double seconds,
            double secondsPerRank,
            double limit,
            double limitPerRank,
            double damagePerRisen,
            double traitorChance) {

        public double chanceAt(int rank) {
            return rank < 1 ? 0 : chance + chancePerRank * (rank - 1);
        }

        public double secondsAt(int rank) {
            return rank < 1 ? 0 : seconds + secondsPerRank * (rank - 1);
        }

        public int limitAt(int rank) {
            return rank < 1 ? 0 : (int) Math.round(limit + limitPerRank * (rank - 1));
        }
    }

    private static final class Risen {
        final UUID owner;
        final Mob mob;
        int ticksLeft;

        Risen(UUID owner, Mob mob, int ticksLeft) {
            this.owner = owner;
            this.mob = mob;
            this.ticksLeft = ticksLeft;
        }
    }

    private final Numbers numbers;
    private final DoubleSupplier random;
    private final Map<UUID, Risen> risen = new HashMap<>();

    public Necromancer(Numbers numbers, DoubleSupplier random) {
        this.numbers = numbers;
        this.random = random;
    }

    /** The % of damage a player loses: {@code damagePerRisen} for each ally up. Traitors never count. */
    public double damagePercent(Player owner) {
        return -numbers.damagePerRisen() * allies(owner.getUniqueId());
    }

    /** How many allies of {@code owner} are up. */
    public int allies(UUID owner) {
        return (int) risen.values().stream()
                .filter(r -> r.owner.equals(owner) && RisenMobs.isAlly(r.mob))
                .count();
    }

    /** All the risen mobs tracked (allies and traitors). */
    public int tracked() {
        return risen.size();
    }

    /**
     * Rolls the raise of {@code dead} (a hostile mob {@code owner} killed at Rank {@code rank}). Returns the new risen
     * mob, or null. The caller checks the mob may rise (not a boss, a Bearer...).
     */
    public @Nullable Mob tryRaise(LivingEntity dead, Player owner, int rank) {
        if (rank < 1 || random.getAsDouble() * 100 >= numbers.chanceAt(rank)) {
            return null;
        }
        boolean traitor = random.getAsDouble() * 100 < numbers.traitorChance();
        if (!traitor && allies(owner.getUniqueId()) >= numbers.limitAt(rank)) {
            return null;
        }
        Location at = dead.getLocation();
        Class<? extends Entity> type = dead.getType().getEntityClass();
        if (type == null || !Mob.class.isAssignableFrom(type) || at.getWorld() == null) {
            return null;
        }
        @SuppressWarnings("unchecked")
        Class<Mob> mobType = (Class<Mob>) type;
        Mob mob = at.getWorld().spawn(at, mobType, CreatureSpawnEvent.SpawnReason.CUSTOM, entity -> {
            if (traitor) {
                RisenMobs.markTraitor(entity, owner.getUniqueId());
            } else {
                RisenMobs.markAlly(entity, owner.getUniqueId());
            }
        });
        mob.setRemoveWhenFarAway(true);
        mob.setCanPickupItems(false);
        int ticks = (int) Math.round(numbers.secondsAt(rank) * 20);
        risen.put(mob.getUniqueId(), new Risen(owner.getUniqueId(), mob, ticks));
        if (traitor) {
            mob.setTarget(owner);
        }
        return mob;
    }

    /** One beat for {@code owner}: time goes down, risen mobs pick a fight, the ones out of time crumble. */
    public List<Mob> beat(Player owner) {
        return beat(owner, mob -> {});
    }

    /** Same, and {@code crumbled} gets each mob whose time ran out, just before it is removed (for the effect). */
    public List<Mob> beat(Player owner, Consumer<Mob> crumbled) {
        List<Mob> alive = new ArrayList<>();
        for (Risen r : List.copyOf(risen.values())) {
            if (!r.owner.equals(owner.getUniqueId())) {
                continue;
            }
            r.ticksLeft -= PERIOD_TICKS;
            if (!r.mob.isValid() || r.mob.isDead()) {
                remove(r);
                continue;
            }
            if (r.ticksLeft <= 0) {
                crumbled.accept(r.mob);
                remove(r);
                continue;
            }
            alive.add(r.mob);
            if (RisenMobs.isTraitor(r.mob)) {
                r.mob.setTarget(owner);
            } else {
                fight(owner, r.mob);
            }
        }
        return alive;
    }

    private void fight(Player owner, Mob ally) {
        LivingEntity current = ally.getTarget();
        if (current != null && ZapTargets.isTarget(current)) {
            return;
        }
        List<LivingEntity> found = ZapTargets.hostilesNear(owner.getLocation(), SEARCH_RADIUS, 1);
        if (found.isEmpty()) {
            ally.setTarget(null);
            return;
        }
        LivingEntity enemy = found.get(0);
        ally.setTarget(enemy);
        // They fight back, unless they are busy with a player.
        if (enemy instanceof Mob hostile && !(hostile.getTarget() instanceof Player)) {
            hostile.setTarget(ally);
        }
    }

    /** The mob died or was removed outside a beat. */
    public void forget(Entity mob) {
        risen.remove(mob.getUniqueId());
    }

    /** Crumbles every risen mob of {@code owner} (logout). */
    public void removeAllOf(UUID owner) {
        for (Risen r : List.copyOf(risen.values())) {
            if (r.owner.equals(owner)) {
                remove(r);
            }
        }
    }

    /** Crumbles every risen mob (stop). */
    public void removeAll() {
        for (Risen r : List.copyOf(risen.values())) {
            remove(r);
        }
    }

    private void remove(Risen r) {
        risen.remove(r.mob.getUniqueId());
        if (r.mob.isValid()) {
            r.mob.remove();
        }
    }

    /** True when a risen ally must not hurt {@code victim}: a player, a pet, an Allay or another ally. */
    public static boolean spares(Entity victim) {
        return victim instanceof Player
                || victim instanceof Allay
                || (victim instanceof Tameable pet && pet.isTamed())
                || RisenMobs.isAlly(victim);
    }
}

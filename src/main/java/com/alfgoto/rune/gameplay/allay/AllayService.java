package com.alfgoto.rune.gameplay.allay;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;
import java.util.logging.Level;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * The one Allay of each player (D36). It appears while at least one Allay Rune is active on the player (Player Rune,
 * worn Armor Rune, Tool Rune in the main hand) and leaves when none is.
 *
 * <p>Safety: the entity is not persistent and carries a marker. Minecraft may still save it with its chunk, so
 * orphans are removed on load (and a leftover from a crash or a plugin reload is removed). At most one Allay is registered per player; any other marked Allay is removed.
 */
public final class AllayService {

    private final NamespacedKey ownerKey;
    private final Plugin plugin;
    private final ActiveEffects effects;
    private final RuneRegistry runes;
    private final Map<UUID, UUID> allays = new ConcurrentHashMap<>();
    private final double maxDistance;
    private final double followDistance;
    private final double speed;
    private final double arriveDistance;
    private final int actionTimeoutBeats;
    private final Map<UUID, Trip> trips = new ConcurrentHashMap<>();
    private final Map<String, Material> heldByEffect = new ConcurrentHashMap<>();
    private final List<Consumer<Player>> afterActions =
            new CopyOnWriteArrayList<>();
    private volatile ToDoubleFunction<Player> speedFactor = player -> 1;

    /** One Allay action in progress: fly to the spot, act, fly back (D35). */
    private static final class Trip {
        private final Location spot;
        private final Runnable atSpot;
        private boolean returning;
        private int beats;

        Trip(Location spot, Runnable atSpot) {
            this.spot = spot;
            this.atSpot = atSpot;
        }
    }

    public AllayService(
            Plugin plugin,
            ActiveEffects effects,
            RuneRegistry runes,
            double maxDistance,
            double followDistance,
            double speed,
            double arriveDistance,
            int actionTimeoutBeats) {
        this.arriveDistance = arriveDistance;
        this.actionTimeoutBeats = actionTimeoutBeats;
        this.plugin = plugin;
        this.effects = effects;
        this.runes = runes;
        this.maxDistance = maxDistance;
        this.followDistance = followDistance;
        this.speed = speed;
        this.ownerKey = new NamespacedKey(plugin, "allay_owner");
    }

    /** Whether any source is an Allay Rune effect with a value. */
    public static boolean anyAllay(List<Stacking.Source> sources, Set<String> allayEffectIds) {
        for (Stacking.Source source : sources) {
            if (source.value() > 0 && allayEffectIds.contains(source.effectId())) {
                return true;
            }
        }
        return false;
    }

    private Set<String> allayEffectIds() {
        Set<String> ids = new HashSet<>();
        for (Rune rune : runes.all()) {
            if (rune.look() == RuneLook.ALLAY) {
                ids.add(rune.effect().effect().id());
            }
        }
        return ids;
    }

    /** Whether {@code player} has an Allay Rune active now (player, worn armor, a tool in the hotbar or offhand). */
    public boolean isActive(Player player) {
        Set<String> ids = allayEffectIds();
        if (ids.isEmpty()) {
            return false;
        }
        return anyAllay(effects.sources(player), ids)
                || effects.hotbar(player).stream().anyMatch(tool -> anyAllay(tool.sources(), ids));
    }

    /** The Allay of {@code player}, if it exists. */
    public Optional<Allay> allayOf(Player player) {
        UUID id = allays.get(player.getUniqueId());
        if (id == null) {
            return Optional.empty();
        }
        if (plugin.getServer().getEntity(id) instanceof Allay allay && allay.isValid()) {
            return Optional.of(allay);
        }
        allays.remove(player.getUniqueId());
        return Optional.empty();
    }

    /** Whether {@code entity} is an Allay of this service. */
    public boolean isServiceAllay(Entity entity) {
        return entity instanceof Allay
                && entity.getPersistentDataContainer().has(ownerKey, PersistentDataType.STRING);
    }

    /** Spawns or removes the Allay so it matches the active Runes of {@code player}. */
    public void sync(Player player) {
        if (!player.isOnline() || !isActive(player)) {
            remove(player.getUniqueId());
            return;
        }
        if (allayOf(player).isEmpty()) {
            spawn(player);
        }
    }

    /** Says which item the Allay shows for the Allay Rune with this effect id (it holds it when it appears). */
    public void registerHeld(String effectId, Material item) {
        heldByEffect.put(effectId, item);
    }

    /** The item of the first active Allay Rune that has one, or null (then the hands stay empty). */
    private Material startingItem(Player player) {
        return java.util.stream.Stream.concat(
                        effects.sources(player).stream(),
                        effects.hotbar(player).stream().flatMap(tool -> tool.sources().stream()))
                .filter(source -> source.value() > 0)
                .map(source -> heldByEffect.get(source.effectId()))
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(null);
    }

    private void spawn(Player player) {
        // A marked Allay of this owner that we lost track of is removed first: never two.
        removeMarked(player.getUniqueId());
        Location at = player.getLocation().add(0, 1.5, 0);
        Allay allay = player.getWorld().spawn(at, Allay.class, a -> {
            a.setPersistent(false);
            a.setRemoveWhenFarAway(false);
            a.setInvulnerable(true);
            a.setCanPickupItems(false);
            a.setCanDuplicate(false);
            a.setAware(false);
            a.setCollidable(false);
            a.getPersistentDataContainer()
                    .set(ownerKey, PersistentDataType.STRING, player.getUniqueId().toString());
        });
        allays.put(player.getUniqueId(), allay.getUniqueId());
        hold(allay, startingItem(player));
    }

    /** Sets how much faster a player's Allay is (1 = normal): flight and cooldowns. Feral Allay gives it. */
    public void speedFactor(ToDoubleFunction<Player> factor) {
        this.speedFactor = factor;
    }

    /** The Allay speed factor of {@code player}: 1 normally, more with Feral Allay. */
    public double speedFactorOf(Player player) {
        return Math.max(1, speedFactor.applyAsDouble(player));
    }

    /** A cooldown of {@code seconds}, shorter by the Allay speed factor of {@code player}. */
    public double faster(Player player, double seconds) {
        return seconds / speedFactorOf(player);
    }

    /** Runs {@code listener} after each Allay trip action (the Allay has acted and flies back). */
    public void afterAction(Consumer<Player> listener) {
        afterActions.add(listener);
    }

    /** Whether the Allay of {@code player} is away on an action. */
    public boolean busy(Player player) {
        return trips.containsKey(player.getUniqueId());
    }

    /**
     * The shared Allay action (D35): the Allay flies to {@code spot} (it may go beyond its max distance), runs
     * {@code atSpot} when it arrives, then flies back. False when the player has no Allay or it is already busy.
     * {@code atSpot} runs on the main thread, at most once, and not at all if the trip is cancelled.
     *
     * <p>{@code held} is shown in the Allay's hand and <b>stays</b> after the trip: it only changes when a later
     * action needs another item. Display only: it never drops, and it never changes what is broken. Null or air =
     * keep what it holds.
     */
    public boolean send(Player player, Location spot, Material held, Runnable atSpot) {
        if (allayOf(player).isEmpty() || busy(player) || !spot.getWorld().equals(player.getWorld())) {
            return false;
        }
        trips.put(player.getUniqueId(), new Trip(spot.clone(), atSpot));
        if (held != null && !held.isAir()) {
            allayOf(player).ifPresent(allay -> hold(allay, held));
        }
        return true;
    }

    /**
     * Shows {@code item} in the Allay's hand for an action it does without a trip (it shoots from where it is). It
     * stays, like after a trip. Nothing changes while the Allay is away on a trip.
     */
    public void show(Player player, Material item) {
        if (!busy(player)) {
            allayOf(player).ifPresent(allay -> hold(allay, item));
        }
    }

    /** Puts {@code item} in the main hand of {@code allay} (display only: never drops); null or air empties it. */
    static void hold(Allay allay, Material item) {
        var equipment = allay.getEquipment();
        equipment.setItemInMainHand(item == null || item.isAir() ? null : new ItemStack(item));
        equipment.setDropChance(EquipmentSlot.HAND, 0f);
    }

    /** Removes the Allay of {@code owner} (and any marked leftover of theirs). */
    public void remove(UUID owner) {
        trips.remove(owner);
        UUID id = allays.remove(owner);
        if (id != null && plugin.getServer().getEntity(id) instanceof Allay allay) {
            allay.remove();
        }
        removeMarked(owner);
    }

    private void removeMarked(UUID owner) {
        for (World world : plugin.getServer().getWorlds()) {
            for (Allay allay : world.getEntitiesByClass(Allay.class)) {
                String marked = allay.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
                if (owner.toString().equals(marked) && !allay.getUniqueId().equals(allays.get(owner))) {
                    allay.remove();
                }
            }
        }
    }

    /** Removes every Allay marked by this service (startup after a crash or reload, shutdown). */
    public void removeAll() {
        allays.clear();
        trips.clear();
        for (World world : plugin.getServer().getWorlds()) {
            for (Allay allay : world.getEntitiesByClass(Allay.class)) {
                if (allay.getPersistentDataContainer().has(ownerKey, PersistentDataType.STRING)) {
                    allay.remove();
                }
            }
        }
    }

    /** Removes a marked Allay that is not the registered Allay of its owner (an orphan from a reloaded chunk). */
    public void removeIfOrphan(Entity entity) {
        if (!isServiceAllay(entity)) {
            return;
        }
        String owner = entity.getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        try {
            if (entity.getUniqueId().equals(allays.get(UUID.fromString(owner)))) {
                return;
            }
        } catch (IllegalArgumentException e) {
            // A bad marker: remove it below.
        }
        entity.remove();
    }

    /** One beat: keeps the Allay within reach of its player, across dimensions. */
    public void follow(Player player) {
        Optional<Allay> found = allayOf(player);
        if (found.isEmpty()) {
            // Removed by something else (/kill, another plugin): bring it back if a Rune still asks for it.
            if (isActive(player)) {
                spawn(player);
            }
            return;
        }
        Allay allay = found.get();
        Location target = player.getLocation().add(0, 1.5, 0);
        boolean sameWorld = allay.getWorld().equals(player.getWorld());
        Trip trip = trips.get(player.getUniqueId());
        if (trip != null) {
            if (sameWorld && trip(player, allay, trip, target)) {
                return;
            }
            trips.remove(player.getUniqueId());
        }
        double distance = sameWorld ? allay.getLocation().distance(target) : Double.MAX_VALUE;
        switch (AllayFollow.decide(sameWorld, distance, followDistance, maxDistance)) {
            case TELEPORT -> {
                allay.teleport(target);
                allay.setVelocity(new Vector());
            }
            case FLY -> allay.setVelocity(
                    target.toVector().subtract(allay.getLocation().toVector()).normalize().multiply(speed));
            case HOVER -> allay.setVelocity(new Vector());
        }
    }

    /** One beat of a trip. True while the trip goes on (the normal follow is skipped). */
    private boolean trip(Player player, Allay allay, Trip trip, Location home) {
        trip.beats++;
        boolean late = trip.beats > actionTimeoutBeats;
        Location goal = trip.returning ? home : trip.spot;
        double distance = allay.getLocation().distance(goal);
        if (!trip.returning) {
            if (distance > arriveDistance) {
                if (late) {
                    return false; // never arrived: the trip ends, no action
                }
                fly(allay, goal, speed * speedFactorOf(player));
                return true;
            }
            trip.returning = true;
            trip.beats = 0;
            try {
                trip.atSpot.run();
            } catch (RuntimeException e) {
                plugin.getLogger().log(Level.SEVERE, "Allay action failed", e);
            }
            for (var listener : afterActions) {
                try {
                    listener.accept(player);
                } catch (RuntimeException e) {
                    plugin.getLogger().log(Level.SEVERE, "Allay after-action failed", e);
                }
            }
            return true;
        }
        if (distance <= followDistance) {
            return false; // home: the normal follow takes over
        }
        if (late) {
            return false; // too slow: the normal follow teleports it back if it is too far
        }
        fly(allay, goal, speed * speedFactorOf(player));
        return true;
    }

    private void fly(Allay allay, Location goal, double perTick) {
        allay.setVelocity(goal.toVector().subtract(allay.getLocation().toVector()).normalize().multiply(perTick));
    }
}

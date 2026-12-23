package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolMastery;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerPickupArrowEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * Thrown Rune tridents (docs/jobs/combat-archery/trident.md).
 *
 * <p>At the throw the trident remembers its damage and itself ({@link ShotWeapon}), so swapping items changes nothing,
 * and it gets Loyalty on the <b>entity</b> (the item has no enchantment). It always comes back: below the world it
 * turns around, and when vanilla Loyalty cannot bring it (too far, too long, another world, the owner leaves or dies)
 * it is handed straight back. An item is only ever given after its entity was removed, so it can't be doubled.
 */
public final class ThrownTridents implements Listener, ToolMastery.AwayWeapons {

    /**
     * @param loyalty the Loyalty level set on the thrown trident
     * @param maxTicks a trident still out after this long is handed back
     * @param maxDistance a trident farther than this from its player is handed back
     * @param throwDamage damage of a thrown hit, before the damage %
     */
    public record Settings(int loyalty, int maxTicks, double maxDistance, double throwDamage) {}

    /** Follows the way out of every thrown Rune trident. */
    public interface FlightWatcher {
        /**
         * The trident went from {@code from} to {@code to} in one tick, before or while hitting something (never on
         * its way back). True when this throw is used up: no watcher is told about it again.
         */
        boolean moved(Player owner, Trident trident, Location from, Location to);
    }

    private static final class Flight {
        private final Trident trident;
        private final UUID owner;
        private final ItemStack weapon;
        private int ticks;
        /** Where it was at the last tick. */
        private Location last;
        /** False once it hit something, or a watcher used the throw up. */
        private boolean watched;

        private Flight(Trident trident, UUID owner, ItemStack weapon) {
            this.trident = trident;
            this.owner = owner;
            this.weapon = weapon;
            this.last = trident.getLocation();
            this.watched = !trident.hasDealtDamage();
        }
    }

    private final Settings settings;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final ShotWeapon shots;
    private final ToolMastery mastery;
    /** Tridents in the air or stuck, by entity id. */
    private final Map<UUID, Flight> flights = new LinkedHashMap<>();

    private final List<FlightWatcher> watchers = new ArrayList<>();

    public ThrownTridents(
            Settings settings, ItemRegistry items, ToolLoadout loadout, ShotWeapon shots, ToolMastery mastery) {
        this.settings = settings;
        this.items = items;
        this.loadout = loadout;
        this.shots = shots;
        this.mastery = mastery;
    }

    public void addFlightWatcher(FlightWatcher watcher) {
        watchers.add(watcher);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof Trident trident) || !(trident.getShooter() instanceof Player player)) {
            return;
        }
        ItemStack weapon = trident.getItemStack();
        Optional<ToolStats> stats = items.of(weapon)
                .flatMap(items::toolStats)
                .filter(found -> found.kind() == ToolKind.TRIDENT);
        if (stats.isEmpty()) {
            return;
        }
        List<Stacking.Source> sources = loadout.sources(weapon, player);
        shots.remember(
                trident,
                WeaponStats.of(settings.throwDamage(), stats.get().attackSpeed(), sources).damage());
        shots.rememberWeapon(trident, weapon);
        track(trident, player.getUniqueId(), weapon);
    }

    private void track(Trident trident, UUID owner, ItemStack weapon) {
        trident.setLoyaltyLevel(settings.loyalty());
        flights.put(trident.getUniqueId(), new Flight(trident, owner, weapon.clone()));
    }

    /** One tick for the tridents of {@code owner}. */
    public void tick(Player owner) {
        if (flights.isEmpty() || owner.isDead()) {
            return;
        }
        for (Flight flight : List.copyOf(flights.values())) {
            if (flight.owner.equals(owner.getUniqueId())) {
                tick(owner, flight);
            }
        }
    }

    private void tick(Player owner, Flight flight) {
        Trident trident = flight.trident;
        if (!trident.isValid()) {
            flights.remove(trident.getUniqueId()); // picked up or removed by the server
            return;
        }
        flight.ticks++;
        // Vanilla Loyalty does not work for a spectator, nor across worlds.
        if (owner.getGameMode() == GameMode.SPECTATOR || !trident.getWorld().equals(owner.getWorld())) {
            recall(owner, flight);
            return;
        }
        // Too long counts even next to the player: a trident stuck there must not be left to despawn.
        if (flight.ticks > settings.maxTicks()
                || trident.getLocation().distance(owner.getLocation()) > settings.maxDistance()) {
            recall(owner, flight);
            return;
        }
        watch(owner, flight);
        // Falling into the void: it turns around before the world deletes it.
        if (!trident.hasDealtDamage() && trident.getLocation().getY() < trident.getWorld().getMinHeight()) {
            trident.setVelocity(new Vector());
            trident.setHasDealtDamage(true); // what makes Loyalty start the trip back
        }
    }

    private void watch(Player owner, Flight flight) {
        if (!flight.watched) {
            return;
        }
        Location from = flight.last;
        Location to = flight.trident.getLocation();
        flight.last = to;
        boolean used = watchers.stream().anyMatch(watcher -> watcher.moved(owner, flight.trident, from, to));
        // Read after the move: the tick it hits something still counts.
        flight.watched = !used && !flight.trident.hasDealtDamage();
    }

    /** Removes the entity and returns its item, or empty when the player is owed nothing (a Creative throw). */
    private Optional<ItemStack> take(Flight flight) {
        flights.remove(flight.trident.getUniqueId());
        if (!flight.trident.isValid()) {
            return Optional.empty();
        }
        ItemStack stack = flight.trident.getItemStack();
        boolean owed = flight.trident.getPickupStatus() == AbstractArrow.PickupStatus.ALLOWED;
        flight.trident.remove();
        return owed ? Optional.of(stack) : Optional.empty();
    }

    private void recall(Player owner, Flight flight) {
        take(flight).ifPresent(stack -> GiveSubcommand.give(owner, stack));
    }

    private List<Flight> flightsOf(UUID owner) {
        return flights.values().stream().filter(flight -> flight.owner.equals(owner)).toList();
    }

    /** Hands every trident of {@code owner} back at once. */
    public void recallAll(Player owner) {
        flightsOf(owner.getUniqueId()).forEach(flight -> recall(owner, flight));
    }

    /** Smite and Bane of Arthropods of the thrown weapon (its other damage % is already in the hit). */
    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (!(event.getDamager() instanceof Trident trident)) {
            return;
        }
        @Nullable Player thrower = trident.getShooter() instanceof Player player ? player : null;
        shots.weaponOf(trident).ifPresent(weapon -> event.setDamage(WeaponDamage.applyAgainst(
                event.getDamage(),
                loadout.sources(weapon, thrower),
                WeaponDamageListener.mobTypes(event.getEntity().getType()))));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPickup(PlayerPickupArrowEvent event) {
        flights.remove(event.getArrow().getUniqueId());
    }

    /** A portal would give the trident a new entity without its Loyalty: it stays on this side. */
    @EventHandler(ignoreCancelled = true)
    public void onPortal(EntityPortalEvent event) {
        if (flights.containsKey(event.getEntity().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    /** A thrown trident is part of the inventory: it drops (or is kept) with the rest. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        flightsOf(player.getUniqueId()).forEach(flight -> take(flight).ifPresent(stack -> {
            if (event.getKeepInventory()) {
                GiveSubcommand.give(player, stack);
            } else {
                event.getDrops().add(stack);
            }
        }));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        recallAll(event.getPlayer());
    }

    /** A saved trident (after a crash) comes back with its chunk: give it its Loyalty again. */
    @EventHandler
    public void onLoad(EntitiesLoadEvent event) {
        event.getEntities().forEach(this::resume);
    }

    void resume(Entity entity) {
        if (entity instanceof Trident trident
                && shots.damageOf(trident).isPresent()
                && trident.getOwnerUniqueId() != null) {
            shots.weaponOf(trident).ifPresent(weapon -> track(trident, trident.getOwnerUniqueId(), weapon));
        }
    }

    /** A kill by a trident that has not come back yet: Mastery goes on the item in flight. */
    @Override
    public boolean addKill(UUID owner, ItemStack weapon, double share) {
        for (Flight flight : flightsOf(owner)) {
            if (flight.trident.isValid() && flight.weapon.isSimilar(weapon)) {
                ItemStack item = flight.trident.getItemStack();
                mastery.add(item, share);
                flight.trident.setItemStack(item);
                return true;
            }
        }
        return false;
    }
}

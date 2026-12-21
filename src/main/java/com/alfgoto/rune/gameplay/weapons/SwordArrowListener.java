package com.alfgoto.rune.gameplay.weapons;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Sword Arrow: a bow or crossbow shot from the main hand shoots the player's sword (first one with the Rune in the
 * hotbar, then the rest of the inventory) instead of the arrow. The flight reuses the arrow (hidden) so Multishot,
 * Homing and the physics keep working; an item display keeps the blade aligned with the flight direction. The hit is {@link WeaponCopies#hit}
 * with the sword's copy. The sword drops where it lands, unless the bow's Infinity chance keeps it in the inventory.
 * A laser fires no arrow, so it never reaches this listener. One {@code Heartbeat} beat moves every display.
 */
public final class SwordArrowListener implements Listener {

    /** One flying sword (the real one, or a Multishot copy that never drops). */
    private static final class Flight {
        final AbstractArrow arrow;
        final WeaponCopy copy;
        /** The real sword left the inventory and must drop (false: Infinity kept it, or Creative). */
        final boolean drops;
        ItemDisplay display;

        Flight(AbstractArrow arrow, WeaponCopy copy, boolean drops) {
            this.arrow = arrow;
            this.copy = copy;
            this.drops = drops;
        }
    }

    private static final double SHOT_RADIUS = 4;
    private static final int SHOT_MAX_AGE_TICKS = 3;
    /** A dropped sword this far under the world's bottom is lost to the void: it goes back to its owner. */
    private static final int VOID_MARGIN = 16;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final ActiveEffects effects;
    private final WeaponCopies copies;
    private final NamespacedKey virtualAmmoKey;
    private final Map<UUID, List<Flight>> flights = new HashMap<>();
    private final Map<UUID, List<Item>> dropped = new HashMap<>();

    public SwordArrowListener(
            Plugin plugin, ItemRegistry items, ToolLoadout loadout, ActiveEffects effects, WeaponCopies copies) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
        this.effects = effects;
        this.copies = copies;
        this.virtualAmmoKey = new NamespacedKey(plugin, "sword_arrow_virtual_ammo");
    }

    /**
     * A bow normally refuses to start drawing without an arrow. Give it one temporary, tagged arrow only when the
     * player has a Sword Arrow weapon and no real ammunition. It is consumed by vanilla on release and is never
     * returned; if the draw is cancelled, the temporary item is cleaned up shortly afterwards.
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onUseBow(PlayerInteractEvent event) {
        if ((event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK)
                || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        PlayerInventory inventory = player.getInventory();
        ItemStack held = inventory.getItemInMainHand();
        if (!isRuneBowLike(held)
                || (held.getItemMeta() instanceof CrossbowMeta crossbow && crossbow.hasChargedProjectiles())
                || player.getGameMode() == GameMode.CREATIVE
                || SwordArrow.pickSlot(i -> swordCopy(player, inventory.getItem(i)).isPresent()).isEmpty()
                || hasArrow(player)
                || hasVirtualAmmo(player)) {
            return;
        }
        ItemStack virtualArrow = new ItemStack(Material.ARROW);
        ItemMeta meta = virtualArrow.getItemMeta();
        meta.getPersistentDataContainer().set(virtualAmmoKey, PersistentDataType.BYTE, (byte) 1);
        virtualArrow.setItemMeta(meta);
        if (!inventory.addItem(virtualArrow).isEmpty()) {
            if (!inventory.getItemInOffHand().getType().isAir()) {
                return; // No free inventory slot or offhand: do not make bow use behave unpredictably.
            }
            inventory.setItemInOffHand(virtualArrow);
        }
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> removeVirtualAmmo(player), 100L);
    }

    private boolean hasArrow(Player player) {
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack != null && (stack.getType() == Material.ARROW
                    || stack.getType() == Material.SPECTRAL_ARROW
                    || stack.getType() == Material.TIPPED_ARROW) && !isVirtualAmmo(stack)) {
                return true;
            }
        }
        ItemStack offhand = player.getInventory().getItemInOffHand();
        return offhand != null && (offhand.getType() == Material.ARROW
                || offhand.getType() == Material.SPECTRAL_ARROW
                || offhand.getType() == Material.TIPPED_ARROW) && !isVirtualAmmo(offhand);
    }

    private boolean hasVirtualAmmo(Player player) {
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (isVirtualAmmo(stack)) {
                return true;
            }
        }
        return isVirtualAmmo(player.getInventory().getItemInOffHand());
    }

    private void removeVirtualAmmo(Player player) {
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getStorageContents().length; slot++) {
            if (isVirtualAmmo(inventory.getItem(slot))) {
                inventory.setItem(slot, null);
            }
        }
        if (isVirtualAmmo(inventory.getItemInOffHand())) {
            inventory.setItemInOffHand(null);
        }
    }

    private boolean isVirtualAmmo(ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        return meta != null && meta.getPersistentDataContainer().has(virtualAmmoKey, PersistentDataType.BYTE);
    }

    /** MONITOR: after the damage, Infinity and Multishot listeners. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player shooter)
                || event.getHand() != EquipmentSlot.HAND
                || event.getBow() == null
                || !(event.getProjectile() instanceof AbstractArrow arrow)
                || !isRuneBowLike(event.getBow())) {
            return;
        }
        PlayerInventory inventory = shooter.getInventory();
        Map<Integer, WeaponCopy> found = new HashMap<>();
        var slot = SwordArrow.pickSlot(i -> {
            Optional<WeaponCopy> sword = swordCopy(shooter, inventory.getItem(i));
            sword.ifPresent(c -> found.put(i, c));
            return sword.isPresent();
        });
        if (slot.isEmpty()) {
            return;
        }
        List<Stacking.Source> bow = effects.tool(shooter);
        WeaponCopy sword = found.get(slot.getAsInt());
        WeaponCopy copy = SwordArrow.shotCopy(sword, bow, event.getForce());
        boolean creative = shooter.getGameMode() == GameMode.CREATIVE;
        boolean leaves = !creative && !SwordArrow.keeps(bow, ThreadLocalRandom.current());
        if (leaves) {
            inventory.setItem(slot.getAsInt(), null);
        }
        // The shot does not use the arrow: vanilla already took it, so it goes back (Infinity already did if it saved it).
        ItemStack used = event.getConsumable();
        if (!creative
                && arrow.getPickupStatus() == AbstractArrow.PickupStatus.ALLOWED
                && used != null
                && !used.getType().isAir()
                && !isVirtualAmmo(used)) {
            InfinityListener.giveBack(shooter, used);
        }
        arrow.setPickupStatus(AbstractArrow.PickupStatus.DISALLOWED);
        // The base flight starts now, so an arrow that hits in its first tick is still the sword.
        List<Flight> list = flights.computeIfAbsent(shooter.getUniqueId(), id -> new ArrayList<>());
        add(list, new Flight(arrow, copy, leaves));
        // Multishot's extra shots are spawned after this event: collect them next tick.
        plugin.getServer().getScheduler().runTask(plugin, () -> startExtras(shooter, arrow, copy));
    }

    private void startExtras(Player shooter, AbstractArrow base, WeaponCopy copy) {
        List<Flight> list = flights.get(shooter.getUniqueId());
        if (list == null) {
            return; // the shooter quit in that tick
        }
        // Multishot's extra shots: copies of the same arrow, spawned this tick near the shooter. They hit, never drop.
        for (Entity near : shooter.getNearbyEntities(SHOT_RADIUS, SHOT_RADIUS, SHOT_RADIUS)) {
            if (near instanceof AbstractArrow extra
                    && extra != base
                    && extra.getTicksLived() <= SHOT_MAX_AGE_TICKS
                    && shooter.equals(extra.getShooter())
                    && extra.getPickupStatus() == AbstractArrow.PickupStatus.DISALLOWED
                    && list.stream().noneMatch(f -> f.arrow == extra)) {
                add(list, new Flight(extra, copy, false));
            }
        }
    }

    private void add(List<Flight> list, Flight flight) {
        flight.arrow.setVisibleByDefault(false);
        Location at = flight.arrow.getLocation();
        flight.display = at.getWorld().spawn(at, ItemDisplay.class, display -> {
            display.setItemStack(flight.copy.weapon());
            display.setPersistent(false);
            display.setTeleportDuration(1);
            display.setInterpolationDuration(2);
        });
        list.add(flight);
    }

    /** HIGH: the flying sword lands (block or mob). The arrow is removed before it can do its own damage. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onHit(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow) || !(arrow.getShooter() instanceof Player owner)) {
            return;
        }
        List<Flight> list = flights.get(owner.getUniqueId());
        Flight flight = list == null ? null : list.stream().filter(f -> f.arrow == arrow).findFirst().orElse(null);
        if (flight == null) {
            return;
        }
        list.remove(flight);
        Location at = arrow.getLocation();
        Entity hit = event.getHitEntity();
        arrow.remove();
        flight.display.remove();
        event.setCancelled(true);
        if (hit instanceof LivingEntity target && !target.equals(owner)) {
            copies.hit(flight.copy, owner, target);
            at = target.getLocation();
        }
        if (flight.drops) {
            drop(owner, flight.copy.weapon(), at);
        }
    }

    private void drop(Player owner, ItemStack sword, Location at) {
        Item item = at.getWorld().dropItem(at, sword, dropped -> {
            dropped.setGlowing(true);
            dropped.setUnlimitedLifetime(true);
            dropped.setInvulnerable(true);
            dropped.setVelocity(new Vector());
        });
        dropped.computeIfAbsent(owner.getUniqueId(), id -> new ArrayList<>()).add(item);
    }

    /** Heartbeat beat (every tick): moves and aligns the displays, gives back lost swords. */
    public void tick(Player player) {
        List<Flight> list = flights.get(player.getUniqueId());
        if (list != null) {
            for (Iterator<Flight> it = list.iterator(); it.hasNext(); ) {
                Flight flight = it.next();
                if (!flight.arrow.isValid()) {
                    // The arrow vanished with no hit (unloaded, despawned): the sword goes back to its owner.
                    flight.display.remove();
                    if (flight.drops) {
                        giveBack(player, flight.copy.weapon());
                    }
                    it.remove();
                    continue;
                }
                flight.display.teleport(flight.arrow.getLocation());
                flight.display.setTransformation(alignToFlight(flight.arrow.getVelocity()));
                flight.display.setInterpolationDelay(0);
            }
        }
        List<Item> mine = dropped.get(player.getUniqueId());
        if (mine != null) {
            mine.removeIf(item -> {
                if (!item.isValid()) {
                    return true; // picked up
                }
                if (item.getLocation().getY() < item.getWorld().getMinHeight() - VOID_MARGIN) {
                    ItemStack stack = item.getItemStack();
                    item.remove();
                    giveBack(player, stack);
                    return true;
                }
                return false;
            });
        }
    }

    /** Keeps the blade axis aligned with the direction of travel; unlike an arrow, the sword does not spin. */
    static Transformation alignToFlight(Vector velocity) {
        Vector direction = velocity.lengthSquared() < 1e-8 ? new Vector(0, 0, 1) : velocity.clone().normalize();
        Quaternionf rotation = new Quaternionf().rotateTo(
                0, 1, 0, (float) direction.getX(), (float) direction.getY(), (float) direction.getZ());
        return new Transformation(new Vector3f(), rotation, new Vector3f(1.2f, 1.2f, 1.2f), new Quaternionf());
    }

    private static void giveBack(Player player, ItemStack sword) {
        for (ItemStack left : player.getInventory().addItem(sword).values()) {
            player.getWorld().dropItem(player.getLocation(), left);
        }
    }

    private Optional<WeaponCopy> swordCopy(Player player, ItemStack stack) {
        if (stack == null || stack.getType().isAir()) {
            return Optional.empty();
        }
        List<Stacking.Source> sources = loadout.sources(stack, player);
        if (!SwordArrow.has(sources)) {
            return Optional.empty();
        }
        return copies.copyOf(stack, sources).filter(WeaponCopy::swordLike);
    }

    private boolean isRuneBowLike(ItemStack weapon) {
        return items.of(weapon)
                .flatMap(items::toolStats)
                .filter(stats -> stats.kind().isBowLike())
                .isPresent();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        removeVirtualAmmo(player);
        List<Flight> list = flights.remove(player.getUniqueId());
        if (list != null) {
            for (Flight flight : list) {
                flight.display.remove();
                flight.arrow.remove();
                if (flight.drops) {
                    giveBack(player, flight.copy.weapon());
                }
            }
        }
        dropped.remove(player.getUniqueId());
    }

    /** Removes every display (plugin disabled). */
    public void clear() {
        flights.values().forEach(list -> list.forEach(f -> f.display.remove()));
        flights.clear();
        dropped.clear();
    }
}

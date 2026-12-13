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
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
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

    public AllayService(
            Plugin plugin,
            ActiveEffects effects,
            RuneRegistry runes,
            double maxDistance,
            double followDistance,
            double speed) {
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

    /** Whether {@code player} has an Allay Rune active now (player, worn armor, held tool). */
    public boolean isActive(Player player) {
        Set<String> ids = allayEffectIds();
        if (ids.isEmpty()) {
            return false;
        }
        return anyAllay(effects.sources(player), ids) || anyAllay(effects.tool(player), ids);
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
    }

    /** Removes the Allay of {@code owner} (and any marked leftover of theirs). */
    public void remove(UUID owner) {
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
}

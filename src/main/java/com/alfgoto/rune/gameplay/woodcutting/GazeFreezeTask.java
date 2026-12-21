package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Creaking Axe: while it is in the main hand, hostile mobs the player looks at freeze (their AI is switched off,
 * like a Creaking watched by a player) and move again as soon as they are no longer looked at. Checked every
 * 5 ticks. Frozen mobs are remembered in memory and all released when the plugin stops.
 */
final class GazeFreezeTask implements Listener {

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects active;
    private final Predicate<ItemStack> isBroken;
    private final double radius;
    private final double minDot;
    private final Map<UUID, Set<UUID>> gazedBy = new HashMap<>();

    /**
     * @param radius how far (in blocks) a mob can be and still freeze
     * @param minDot how centred a mob must be in the view: dot product of the look and the direction to it
     */
    GazeFreezeTask(
            Plugin plugin,
            ItemRegistry items,
            ActiveEffects active,
            Predicate<ItemStack> isBroken,
            double radius,
            double minDot) {
        this.plugin = plugin;
        this.items = items;
        this.active = active;
        this.isBroken = isBroken;
        this.radius = radius;
        this.minDot = minDot;
    }

    void start(Heartbeat heartbeat) {
        heartbeat.every(5, (player, effects) -> beat(player));
    }

    @EventHandler
    public void onDisable(PluginDisableEvent event) {
        if (event.getPlugin() == plugin) {
            for (UUID id : frozen()) {
                release(id);
            }
            gazedBy.clear();
        }
    }

    /** A player who leaves no longer looks at anything: no Heartbeat beat will reach them again. */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        update(event.getPlayer().getUniqueId(), Set.of());
    }

    private void beat(Player player) {
        Set<UUID> now = new HashSet<>();
        if (freezes(player)) {
            Location eyes = player.getEyeLocation();
            Vector look = eyes.getDirection();
            double[] lookArray = {look.getX(), look.getY(), look.getZ()};
            for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
                if (!(entity instanceof Monster mob) || !mob.isValid() || IgnoredMobs.isIgnored(mob)) {
                    continue;
                }
                Vector to = mob.getEyeLocation().toVector().subtract(eyes.toVector());
                if (RelicTraits.looksAt(lookArray, new double[] {to.getX(), to.getY(), to.getZ()}, minDot)
                        && player.hasLineOfSight(mob)) {
                    now.add(mob.getUniqueId());
                }
            }
        }
        update(player.getUniqueId(), now);
    }

    /** Stores what one player gazes at; a mob nobody else gazes at any more moves again. */
    private void update(UUID viewer, Set<UUID> now) {
        Set<UUID> before = now.isEmpty() ? gazedBy.remove(viewer) : gazedBy.put(viewer, now);
        for (UUID id : now) {
            if (before == null || !before.contains(id)) {
                if (plugin.getServer().getEntity(id) instanceof Mob mob) {
                    mob.setAware(false);
                }
            }
        }
        if (before != null) {
            Set<UUID> still = frozen();
            for (UUID id : before) {
                if (!still.contains(id)) {
                    release(id);
                }
            }
        }
    }

    private Set<UUID> frozen() {
        Set<UUID> all = new HashSet<>();
        gazedBy.values().forEach(all::addAll);
        return all;
    }

    private boolean freezes(Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        return items.of(tool).isPresent()
                && !isBroken.test(tool)
                && Stacking.total(RelicTraits.FREEZE_GAZERS, active.tool(player)) > 0;
    }

    private void release(UUID id) {
        if (plugin.getServer().getEntity(id) instanceof Mob mob) {
            mob.setAware(true);
        }
    }
}

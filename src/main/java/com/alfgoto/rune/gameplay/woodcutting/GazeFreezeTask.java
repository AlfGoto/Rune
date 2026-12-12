package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashSet;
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
    private final Set<UUID> frozen = new HashSet<>();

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

    void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 5L, 5L);
    }

    @EventHandler
    public void onDisable(PluginDisableEvent event) {
        if (event.getPlugin() == plugin) {
            for (UUID id : new HashSet<>(frozen)) {
                release(id);
            }
        }
    }

    private void tick() {
        Set<UUID> now = new HashSet<>();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (!freezes(player)) {
                continue;
            }
            Location eyes = player.getEyeLocation();
            Vector look = eyes.getDirection();
            double[] lookArray = {look.getX(), look.getY(), look.getZ()};
            for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
                if (!(entity instanceof Monster mob) || !mob.isValid()) {
                    continue;
                }
                Vector to = mob.getEyeLocation().toVector().subtract(eyes.toVector());
                if (RelicTraits.looksAt(lookArray, new double[] {to.getX(), to.getY(), to.getZ()}, minDot)
                        && player.hasLineOfSight(mob)) {
                    now.add(mob.getUniqueId());
                    if (frozen.add(mob.getUniqueId())) {
                        mob.setAware(false);
                    }
                }
            }
        }
        for (UUID id : new HashSet<>(frozen)) {
            if (!now.contains(id)) {
                release(id);
            }
        }
    }

    private boolean freezes(Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        return items.of(tool).isPresent()
                && !isBroken.test(tool)
                && Stacking.total(RelicTraits.FREEZE_GAZERS, active.tool(player)) > 0;
    }

    private void release(UUID id) {
        frozen.remove(id);
        if (plugin.getServer().getEntity(id) instanceof Mob mob) {
            mob.setAware(true);
        }
    }
}

package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.Burning;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.Withering;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;

/**
 * The Phantom Dagger Trait: a kill with it makes the player invisible for {@link #CLOAK} seconds. Mobs within
 * {@code radius} blocks drop them as a target, and no mob can target them until it ends. A kill by the dagger in the
 * hand, by a weapon copy of it, or by a Wither wound or a fire it made all count.
 */
final class PhantomListener implements Listener {

    /** Effect id of the Trait binding (its value is the invisibility time in seconds) and of the look. */
    static final String CLOAK = "phantom_cloak";

    private final Plugin plugin;
    private final ActiveEffects effects;
    private final ToolLoadout loadout;
    private final WeaponCopies copies;
    private final Withering withering;
    private final Burning burning;
    private final double radius;
    /** Players no mob can target, with the task that ends it. */
    private final Map<UUID, BukkitTask> cloaked = new HashMap<>();

    PhantomListener(Plugin plugin, ActiveEffects effects, ToolLoadout loadout, WeaponCopies copies,
            Withering withering, Burning burning, double radius) {
        this.plugin = plugin;
        this.effects = effects;
        this.loadout = loadout;
        this.copies = copies;
        this.withering = withering;
        this.burning = burning;
        this.radius = radius;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || IgnoredMobs.isIgnored(mob)) {
            return;
        }
        Player killer = mob.getKiller();
        if (killer == null) {
            return;
        }
        ItemStack fire = burning.hurtingWeapon(mob);
        List<Stacking.Source> sources;
        if (fire != null) {
            sources = loadout.sources(fire, killer);
        } else if (mob.getLastDamageCause() instanceof EntityDamageByEntityEvent hit
                && hit.getDamager().equals(killer)) {
            sources = killingSources(killer, hit.getCause());
        } else {
            return;
        }
        double seconds = Stacking.total(CLOAK, sources);
        if (seconds > 0) {
            cloak(killer, (int) Math.round(seconds * 20));
        }
    }

    /** The effects of the weapon that killed: a Wither wound's weapon, a weapon copy, or the one in the hand. */
    private List<Stacking.Source> killingSources(Player killer, DamageCause cause) {
        ItemStack wound = withering.hurtingWeapon();
        if (wound != null && !wound.getType().isAir()) {
            return loadout.sources(wound, killer);
        }
        var copy = copies.hittingCopy();
        if (copy != null) {
            return copy.sources();
        }
        boolean melee = cause == DamageCause.ENTITY_ATTACK || cause == DamageCause.ENTITY_SWEEP_ATTACK;
        return melee ? effects.tool(killer) : List.of();
    }

    private void cloak(Player player, int ticks) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, ticks, 0, false, false, true));
        UUID id = player.getUniqueId();
        BukkitTask before =
                cloaked.put(id, Bukkit.getScheduler().runTaskLater(plugin, () -> cloaked.remove(id), ticks));
        if (before != null) {
            before.cancel();
        }
        // The entity scan is a box: keep only the mobs within the radius.
        for (Entity near : player.getNearbyEntities(radius, radius, radius)) {
            if (near instanceof Mob mob && player.equals(mob.getTarget())
                    && mob.getLocation().distanceSquared(player.getLocation()) <= radius * radius) {
                mob.setTarget(null);
            }
        }
        EffectUsedEvent.fire(player, CLOAK, player.getLocation().add(0, 1, 0), List.of(), 0);
    }

    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent event) {
        if (event.getTarget() instanceof Player player && cloaked.containsKey(player.getUniqueId())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        forget(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer());
    }

    private void forget(Player player) {
        BukkitTask task = cloaked.remove(player.getUniqueId());
        if (task != null) {
            task.cancel();
        }
    }
}

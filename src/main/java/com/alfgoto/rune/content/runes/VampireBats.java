package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.combat.RewardlessMobs;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.util.Vector;

/**
 * The bats of a vampire: always {@code count} real bats around them while the curse is on. Only a look. Never saved
 * with the world, no loot, no XP, ignored by every Rune. A killed bat comes back after {@code respawnTicks}.
 */
final class VampireBats implements Listener {

    /** Config {@code runes.vampire}. */
    record Numbers(int count, int respawnTicks, double range) {}

    /** The bats of one vampire, and when each missing one comes back. */
    private static final class Colony {
        final List<Bat> bats = new ArrayList<>();
        final List<Integer> comeBackAt = new ArrayList<>();
    }

    private final Numbers numbers;
    private final Map<UUID, Colony> colonies = new HashMap<>();

    VampireBats(Numbers numbers) {
        this.numbers = numbers;
    }

    /** One beat of the player's bats. {@code cursed}: the weapon is in the hotbar. */
    void beat(Player player, boolean cursed) {
        if (!cursed || player.isDead()) {
            release(player.getUniqueId());
            return;
        }
        Colony colony = colonies.computeIfAbsent(player.getUniqueId(), id -> newColony());
        int now = Bukkit.getCurrentTick();
        // A bat that died or went away: another comes back later.
        for (Bat bat : List.copyOf(colony.bats)) {
            if (!bat.isValid()) {
                colony.bats.remove(bat);
                colony.comeBackAt.add(now + numbers.respawnTicks());
            }
        }
        for (int i = colony.comeBackAt.size() - 1; i >= 0; i--) {
            if (now >= colony.comeBackAt.get(i) && colony.bats.size() < numbers.count()) {
                colony.comeBackAt.remove(i);
                colony.bats.add(spawn(player));
                EffectUsedEvent.fire(player, "vampire_bat_puff", player.getLocation().add(0, 1.5, 0), List.of(), 0);
            }
        }
        for (Bat bat : colony.bats) {
            stayClose(player, bat);
        }
    }

    private Colony newColony() {
        Colony colony = new Colony();
        // They are there at once: the first ones are due now.
        for (int i = 0; i < numbers.count(); i++) {
            colony.comeBackAt.add(0);
        }
        return colony;
    }

    /** The bats alive for the player, for tests. */
    List<Bat> batsOf(UUID id) {
        Colony colony = colonies.get(id);
        return colony == null ? List.of() : List.copyOf(colony.bats);
    }

    private Bat spawn(Player player) {
        Location at = player.getLocation().add(0, 2, 0);
        return player.getWorld().spawn(at, Bat.class, bat -> {
            bat.setPersistent(false);
            bat.setSilent(true);
            bat.setAwake(true);
            IgnoredMobs.mark(bat);
            RewardlessMobs.mark(bat);
        });
    }

    private void stayClose(Player player, Bat bat) {
        Location home = player.getLocation().add(0, 2, 0);
        if (!bat.getWorld().equals(player.getWorld()) || bat.getLocation().distanceSquared(home) > numbers.range() * numbers.range() * 4) {
            bat.teleport(home);
            return;
        }
        if (bat.getLocation().distanceSquared(home) > numbers.range() * numbers.range()) {
            Vector back = home.toVector().subtract(bat.getLocation().toVector()).normalize().multiply(0.4);
            bat.setVelocity(back);
        }
    }

    /** Removes every bat of the player. They leave with the weapon, a logout, a death. */
    void release(UUID id) {
        Colony colony = colonies.remove(id);
        if (colony != null) {
            colony.bats.forEach(Entity::remove);
        }
    }

    void releaseAll() {
        List.copyOf(colonies.keySet()).forEach(this::release);
    }

    boolean isVampireBat(Entity entity) {
        return ownerOf(entity) != null;
    }

    /** The vampire the bat belongs to, or null. */
    private UUID ownerOf(Entity entity) {
        if (!(entity instanceof Bat bat)) {
            return null;
        }
        for (Map.Entry<UUID, Colony> entry : colonies.entrySet()) {
            if (entry.getValue().bats.contains(bat)) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** Only the vampire's own hits and shots are cancelled. Other players can still kill a bat. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        UUID owner = ownerOf(event.getEntity());
        if (owner == null) {
            return;
        }
        Entity damager = event.getDamager();
        ProjectileSource shooter = damager instanceof org.bukkit.entity.Projectile p ? p.getShooter() : null;
        Entity attacker = damager instanceof Player ? damager : shooter instanceof Player s ? s : null;
        if (attacker != null && attacker.getUniqueId().equals(owner)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (isVampireBat(event.getEntity())) {
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }

    @EventHandler
    public void onTarget(EntityTargetEvent event) {
        if (isVampireBat(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        release(event.getPlayer().getUniqueId());
    }
}

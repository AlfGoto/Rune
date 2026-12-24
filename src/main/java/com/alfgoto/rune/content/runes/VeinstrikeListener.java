package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.SwingStrength;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Veinstrike: a full hit runs through the linked mobs of the same type. The hit plans the whole vein
 * ({@link VeinstrikeChain}), then the shared Heartbeat deals it ring by ring, {@link VeinstrikeModule#RING_TICKS}
 * apart. Each linked hit is a weapon copy hit, so every effect of the weapon works on it and the kill counts for it.
 */
final class VeinstrikeListener implements Listener {

    /** Config {@code runes.veinstrike}. */
    record Numbers(double linkRange, double fullSwing, int maxHitsPerTick, int maxWaitTicks) {}

    /** One linked hit that waits for its turn. */
    private static final class Waiting {
        final WeaponCopy copy;
        final LivingEntity from;
        final LivingEntity to;
        final int ring;
        final int drawAt;
        final int hitAt;
        boolean drawn;

        Waiting(WeaponCopy copy, VeinstrikeChain.Link<LivingEntity> link, int now) {
            this.copy = copy;
            this.from = link.from();
            this.to = link.to();
            this.ring = link.ring();
            this.drawAt = now + (ring - 1) * VeinstrikeModule.RING_TICKS;
            this.hitAt = now + ring * VeinstrikeModule.RING_TICKS;
        }
    }

    /** The last swing that started a vein: extra damage on the same mob in the same tick starts no second one. */
    private record Started(UUID target, int tick) {}

    private final WeaponCopies copies;
    private final SwingStrength swings;
    private final ShotWeapon shots;
    private final ToolLoadout loadout;
    private final Numbers numbers;
    private final Map<UUID, List<Waiting>> waiting = new HashMap<>();
    private final Map<UUID, Started> started = new HashMap<>();
    /** True while a linked hit is dealt: it never starts another vein. */
    private boolean linking;
    /** The linked hits of the whole server in the tick {@code budgetTick}. */
    private int budgetTick = -1;
    private int dealt;

    VeinstrikeListener(
            WeaponCopies copies, SwingStrength swings, ShotWeapon shots, ToolLoadout loadout, Numbers numbers) {
        this.copies = copies;
        this.swings = swings;
        this.shots = shots;
        this.loadout = loadout;
        this.numbers = numbers;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHit(EntityDamageByEntityEvent event) {
        if (linking || !(event.getEntity() instanceof LivingEntity target) || !ZapTargets.isTarget(target)) {
            return;
        }
        if (event.getDamager() instanceof Trident trident) {
            thrown(trident, target);
            return;
        }
        // Sweep hits, shots and beams have another cause.
        if (!(event.getDamager() instanceof Player player) || event.getCause() != DamageCause.ENTITY_ATTACK) {
            return;
        }
        WeaponCopy copy = copies.hittingCopy();
        if (copy == null) {
            copy = swungCopy(player, target);
        }
        if (copy != null) {
            start(player, copy, target);
        }
    }

    /** A thrown Rune trident is a full hit; a vanilla one remembers no damage. */
    private void thrown(Trident trident, LivingEntity target) {
        if (!(trident.getShooter() instanceof Player owner) || shots.damageOf(trident).isEmpty()) {
            return;
        }
        ItemStack weapon = shots.weaponOf(trident).orElse(null);
        if (weapon != null) {
            copies.copyOf(weapon, loadout.sources(weapon, owner)).ifPresent(copy -> start(owner, copy, target));
        }
    }

    /** The weapon of a full swing of the player's own arm, else null. */
    private @Nullable WeaponCopy swungCopy(Player player, LivingEntity target) {
        if (!swings.isSwing(player, target) || swings.of(player, target) < numbers.fullSwing()) {
            return null;
        }
        Started swing = new Started(target.getUniqueId(), Bukkit.getCurrentTick());
        if (swing.equals(started.put(player.getUniqueId(), swing))) {
            return null;
        }
        return copies.copyOf(player, player.getInventory().getItemInMainHand()).orElse(null);
    }

    private void start(Player owner, WeaponCopy copy, LivingEntity first) {
        int most = (int) Math.round(Stacking.total(VeinstrikeModule.ID, copy.sources()));
        if (most < 2) {
            return;
        }
        List<VeinstrikeChain.Link<LivingEntity>> links = VeinstrikeChain.spread(first, most, this::linkedTo);
        if (links.isEmpty()) {
            return;
        }
        int now = Bukkit.getCurrentTick();
        List<Waiting> queue = waiting.computeIfAbsent(owner.getUniqueId(), id -> new ArrayList<>());
        links.forEach(link -> queue.add(new Waiting(copy, link, now)));
        burst(owner, first, 0);
    }

    /** The mobs linked to {@code mob}: hostile, of the same type, within reach, nearest first. */
    private List<LivingEntity> linkedTo(LivingEntity mob) {
        return ZapTargets.hostilesNear(mob.getLocation(), numbers.linkRange(), Integer.MAX_VALUE).stream()
                .filter(other -> other.getType() == mob.getType() && !other.equals(mob))
                .toList();
    }

    /** One tick of the player's veins: draws the links that are due and deals the hits that arrive. */
    void beat(Player owner) {
        List<Waiting> queue = waiting.get(owner.getUniqueId());
        if (queue == null) {
            return;
        }
        int now = Bukkit.getCurrentTick();
        if (now != budgetTick) {
            budgetTick = now;
            dealt = 0;
        }
        for (Waiting next : List.copyOf(queue)) {
            if (next.to.isDead() || !next.to.isValid() || now - next.hitAt > numbers.maxWaitTicks()) {
                queue.remove(next);
                continue;
            }
            if (!next.drawn && now >= next.drawAt) {
                next.drawn = true;
                draw(owner, next);
            }
            if (now >= next.hitAt && dealt < numbers.maxHitsPerTick()) {
                queue.remove(next);
                dealt++;
                deal(owner, next);
            }
        }
        if (queue.isEmpty()) {
            waiting.remove(owner.getUniqueId(), queue);
        }
    }

    private void deal(Player owner, Waiting next) {
        burst(owner, next.to, next.ring);
        linking = true;
        try {
            copies.hitNoKnockback(next.copy, owner, next.to);
        } finally {
            linking = false;
        }
    }

    private void draw(Player owner, Waiting next) {
        Location from = chest(next.from);
        Location to = chest(next.to);
        if (from.getWorld().equals(to.getWorld())) {
            EffectUsedEvent.fireAlong(owner, "veinstrike_link", List.of(from, to), from.distance(to));
        }
    }

    /** The burst on one mob. The radius of the event is the ring, for the pitch of the note. */
    private void burst(Player owner, LivingEntity mob, int ring) {
        EffectUsedEvent.fire(owner, "veinstrike_hit", chest(mob), List.of(), ring);
    }

    private static Location chest(LivingEntity mob) {
        return mob.getLocation().add(0, mob.getHeight() * 0.65, 0);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        forget(event.getEntity());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        forget(event.getPlayer());
    }

    private void forget(Player player) {
        waiting.remove(player.getUniqueId());
        started.remove(player.getUniqueId());
    }
}

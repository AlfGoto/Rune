package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.CopyShotEvent;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Vector;

/**
 * Ghast Wand: the wand's laser is fired by {@code WandListener}, which fires an {@link EffectUsedEvent} for each shot.
 * This listener counts those shots per player, and on every Nth one (the Trait value) also throws a ghast fireball.
 * The fireball never breaks a block, never lights one, and never hurts the player who threw it.
 */
final class GhastFireballListener implements Listener {

    /** The Trait effect: its value is "one shot in N throws a fireball". */
    static final String EFFECT_ID = "ghast_fireball";

    /** The laser looks of the wands all start with this. */
    private static final String WAND_LOOK = WandsModule.RANGE_EFFECT + "_";

    private final NamespacedKey markKey;
    private final ActiveEffects effects;
    private final float power;
    private final Map<UUID, Integer> shots = new HashMap<>();
    /** The shots of a weapon copy (Allay Marksman), counted apart from the player's own. */
    private final Map<UUID, Integer> copyShots = new HashMap<>();
    private final WeaponCopies copies;

    /** The mark on a copy's fireball that only hurts hostile mobs (1 = the player's own). */
    private static final byte COPY_MARK = 2;
    /** The mark on a copy's fireball that hurts every mob (Arrow Rain). */
    private static final byte ALL_MOBS_MARK = 3;

    GhastFireballListener(Plugin plugin, ActiveEffects effects, WeaponCopies copies, float power) {
        this.copies = copies;
        this.markKey = new NamespacedKey(plugin, "ghast_fireball");
        this.effects = effects;
        this.power = power;
    }

    /** True on every {@code every}-th shot ({@code count} counts from 1). Pure. */
    static boolean isFireballShot(int count, int every) {
        return every > 0 && count % every == 0;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLaser(EffectUsedEvent event) {
        // A weapon copy's beam has the same look: it is counted by onCopyShot, never as the player's shot.
        if (!event.effectId().startsWith(WAND_LOOK) || copies.hittingCopy() != null) {
            return;
        }
        Player player = event.player();
        int every = (int) Stacking.total(EFFECT_ID, effects.tool(player));
        if (every <= 0) {
            return;
        }
        int count = shots.merge(player.getUniqueId(), 1, Integer::sum);
        if (!isFireballShot(count, every)) {
            return;
        }
        LargeFireball fireball = player.launchProjectile(LargeFireball.class, player.getEyeLocation().getDirection());
        fireball.setShooter(player);
        fireball.setYield(power);
        fireball.setIsIncendiary(false);
        fireball.getPersistentDataContainer().set(markKey, PersistentDataType.BYTE, (byte) 1);
    }

    /** A wand copy (Allay Marksman): every Nth of its beams also throws a fireball from where it shot. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onCopyShot(CopyShotEvent event) {
        int every = (int) Stacking.total(EFFECT_ID, event.copy().sources());
        if (event.arrow() != null || every <= 0) {
            return;
        }
        Player player = event.owner();
        if (!isFireballShot(copyShots.merge(player.getUniqueId(), 1, Integer::sum), every)) {
            return;
        }
        byte mark = event.copy().hitsAllMobs() ? ALL_MOBS_MARK : COPY_MARK;
        Vector direction = event.muzzle().getDirection();
        // One block ahead, clear of the Allay.
        Location at = event.muzzle().add(direction);
        at.getWorld().spawn(at, LargeFireball.class, fireball -> {
            fireball.setShooter(player);
            fireball.setDirection(direction);
            fireball.setYield(power);
            fireball.setIsIncendiary(false);
            fireball.getPersistentDataContainer().set(markKey, PersistentDataType.BYTE, mark);
        });
    }

    private boolean isOurs(Entity entity) {
        return entity.getPersistentDataContainer().has(markKey);
    }

    /** No block damage: the explosion hurts mobs only. */
    @EventHandler(priority = EventPriority.HIGH)
    public void onExplode(EntityExplodeEvent event) {
        if (isOurs(event.getEntity())) {
            event.blockList().clear();
        }
    }

    /** A weapon copy's fireball only hurts what its copy may hurt: hostile mobs, or every mob (never a player). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCopyDamage(EntityDamageByEntityEvent event) {
        Byte mark = event.getDamager().getPersistentDataContainer().get(markKey, PersistentDataType.BYTE);
        if (mark == null) {
            return;
        }
        if (mark == COPY_MARK && !ZapTargets.isTarget(event.getEntity())
                || mark == ALL_MOBS_MARK && !LaserShot.isTarget(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    /** The thrower is not hurt by their own fireball. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (isOurs(event.getDamager())
                && event.getDamager() instanceof LargeFireball fireball
                && event.getEntity().equals(fireball.getShooter())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        shots.remove(event.getPlayer().getUniqueId());
        copyShots.remove(event.getPlayer().getUniqueId());
    }
}

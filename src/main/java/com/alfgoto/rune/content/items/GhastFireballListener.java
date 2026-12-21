package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Ghast Wand: the wand's laser is fired by {@code WandListener}, which fires an {@link EffectUsedEvent} for each shot.
 * This listener counts those shots per player, and on every Nth one (the Trait value) also throws a ghast fireball.
 * The fireball never breaks a block, never lights one, and never hurts the player who threw it.
 */
final class GhastFireballListener implements Listener {

    /** The Trait effect: its value is "one shot in N throws a fireball". */
    static final String EFFECT_ID = "ghast_fireball";

    /** The Trait effect of a bow (Sunfire): its value is "one arrow in N also throws a fireball". */
    static final String BOW_EFFECT_ID = "ghast_fireball_bow";

    /** The laser looks of the wands all start with this. */
    private static final String WAND_LOOK = WandsModule.RANGE_EFFECT + "_";

    private final NamespacedKey markKey;
    private final ActiveEffects effects;
    private final float power;
    private final Map<UUID, Integer> shots = new HashMap<>();

    GhastFireballListener(Plugin plugin, ActiveEffects effects, float power) {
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
        if (!event.effectId().startsWith(WAND_LOOK)) {
            return;
        }
        countShot(event.player(), EFFECT_ID);
    }

    /** Sunfire: an arrow shot from the main hand counts like a laser shot. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onArrow(EntityShootBowEvent event) {
        if (event.getEntity() instanceof Player player && event.getHand() == EquipmentSlot.HAND) {
            countShot(player, BOW_EFFECT_ID);
        }
    }

    private void countShot(Player player, String effectId) {
        int every = (int) Stacking.total(effectId, effects.tool(player));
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
    }
}

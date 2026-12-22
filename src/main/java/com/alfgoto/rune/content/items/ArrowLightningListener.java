package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Allay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Storm Bow: an arrow can call lightning where it lands (docs/jobs/combat-archery.md). The Trait effect
 * {@code arrow_lightning} is the chance in %. An arrow of the player carries the chance from the shot (Multishot's
 * copies too); an arrow of a weapon copy (bow turret) reads the copy's effects. Each arrow rolls once.
 *
 * <p>The strike is plain damage, not a real bolt (no fire, no converted mobs), with the Storm armor's look. It is dealt
 * like a laser shot (arrow damage type, caused by the player), so a kill counts for Archery.
 */
final class ArrowLightningListener implements Listener {

    static final String EFFECT = "arrow_lightning";

    private final Plugin plugin;
    private final ActiveEffects effects;
    private final WeaponCopies copies;
    private final double radius;
    private final double damage;
    /** A roll from 0 to 100. */
    private final DoubleSupplier roll;
    /** On an arrow of the player: the lightning chance it was shot with. */
    private final NamespacedKey chanceKey;
    /** On an arrow: it has already rolled. */
    private final NamespacedKey rolledKey;

    ArrowLightningListener(Plugin plugin, ActiveEffects effects, WeaponCopies copies, double radius, double damage,
            DoubleSupplier roll) {
        this.plugin = plugin;
        this.effects = effects;
        this.copies = copies;
        this.radius = radius;
        this.damage = damage;
        this.roll = roll;
        this.chanceKey = new NamespacedKey(plugin, "arrow_lightning");
        this.rolledKey = new NamespacedKey(plugin, "arrow_lightning_rolled");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.getHand() != EquipmentSlot.HAND
                || !(event.getProjectile() instanceof AbstractArrow arrow)) {
            return;
        }
        double chance = Stacking.total(EFFECT, effects.tool(player));
        if (chance > 0) {
            arrow.getPersistentDataContainer().set(chanceKey, PersistentDataType.DOUBLE, chance);
        }
    }

    /** ignoreCancelled: an arrow that goes through a prop mob has not landed. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLand(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)
                || !(arrow.getShooter() instanceof Player player)
                || arrow.getPersistentDataContainer().has(rolledKey)) {
            return;
        }
        WeaponCopy copy = copies.copyOfArrow(arrow);
        double chance = copy != null
                ? Stacking.total(EFFECT, copy.sources())
                : arrow.getPersistentDataContainer().getOrDefault(chanceKey, PersistentDataType.DOUBLE, 0.0);
        if (chance <= 0) {
            return;
        }
        arrow.getPersistentDataContainer().set(rolledKey, PersistentDataType.BYTE, (byte) 1);
        if (roll.getAsDouble() >= chance) {
            return;
        }
        Entity hit = event.getHitEntity();
        // Next tick: the arrow has done its own damage and, on a block, stands where it landed.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            Location at = (hit != null ? hit : arrow).getLocation();
            if (copy == null) {
                strike(player, at, hit, false);
            } else {
                copies.during(copy, () -> strike(player, at, hit, !copy.hitsAllMobs()));
            }
        });
    }

    /**
     * Lightning at {@code at}: hurts the mob the arrow hit and the hostile mobs within the radius. With
     * {@code hostileOnly} (a copy arrow that only hurts hostile mobs), a passive mob the arrow hit is not struck.
     */
    private void strike(Player player, Location at, Entity hit, boolean hostileOnly) {
        if (!player.isOnline()) {
            return;
        }
        EffectUsedEvent.fire(player, StormArmorLineModule.STRIKE, at, List.of(), radius);
        DamageSource source = DamageSource.builder(DamageType.ARROW)
                .withCausingEntity(player)
                .withDirectEntity(player)
                .build();
        List<LivingEntity> targets = new ArrayList<>(ZapTargets.hostilesNear(at, radius, Integer.MAX_VALUE));
        // The mob hit by the player's own arrow (or a rain arrow) is struck even when it is passive.
        if (!hostileOnly && hit instanceof Mob mob && !targets.contains(mob)
                && !(mob instanceof Allay) && !mob.isDead() && !IgnoredMobs.isIgnored(mob)) {
            targets.add(mob);
        }
        for (LivingEntity target : targets) {
            // The arrow just started the invulnerability window: reset it so the strike lands in full.
            target.setNoDamageTicks(0);
            target.damage(damage, source);
        }
    }
}

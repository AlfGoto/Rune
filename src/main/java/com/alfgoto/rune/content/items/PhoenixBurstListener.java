package com.alfgoto.rune.content.items;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.weapons.CopyShotEvent;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.AbstractArrow;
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
 * Phoenix Bow: an arrow it shoots remembers it is a Phoenix arrow. Where it lands, every mob within the radius burns
 * (docs/jobs/combat-archery.md). Only mobs are lit: no fire block is placed, so the world never burns. Multishot
 * arrows are copies of the arrow, so they carry the mark and burst too. Sunfire is a wand: see {@code onWandShot}.
 */
final class PhoenixBurstListener implements Listener {

    /** The Trait effect (an on/off flag) and the look preset. */
    static final String EFFECT_ID = "phoenix_burst";
    /** Look presets for the zone animation (one ring step, one ember step). */
    static final String RING_EFFECT_ID = "phoenix_ring";
    static final String EMBERS_EFFECT_ID = "phoenix_embers";

    /** The mark on an arrow that only burns hostile mobs (1 = it burns every mob). */
    private static final byte COPY_MARK = 2;

    private final NamespacedKey markKey;
    private final ActiveEffects effects;
    private final ItemRegistry items;
    private final double radius;
    private final int burnTicks;
    private final Plugin plugin;
    private final int rings;
    private final int ringInterval;
    private final int emberInterval;

    PhoenixBurstListener(Plugin plugin, ActiveEffects effects, ItemRegistry items, double radius, int burnTicks,
            int rings, int ringInterval, int emberInterval) {
        this.plugin = plugin;
        this.markKey = new NamespacedKey(plugin, "phoenix_arrow");
        this.effects = effects;
        this.items = items;
        this.radius = radius;
        this.burnTicks = burnTicks;
        this.rings = Math.max(1, rings);
        this.ringInterval = Math.max(1, ringInterval);
        this.emberInterval = Math.max(1, emberInterval);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onShoot(EntityShootBowEvent event) {
        if (!(event.getEntity() instanceof Player player)
                || event.getHand() != EquipmentSlot.HAND
                || !(event.getProjectile() instanceof AbstractArrow arrow)
                || Stacking.total(EFFECT_ID, effects.tool(player)) <= 0) {
            return;
        }
        arrow.getPersistentDataContainer().set(markKey, PersistentDataType.BYTE, (byte) 1);
    }

    /** A weapon copy: same burst. It burns only hostile mobs, unless the copy hurts every mob (Arrow Rain). */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onCopyShot(CopyShotEvent event) {
        if (Stacking.total(EFFECT_ID, event.copy().sources()) <= 0) {
            return;
        }
        if (event.arrow() != null) {
            byte mark = event.copy().hitsAllMobs() ? (byte) 1 : COPY_MARK;
            event.arrow().getPersistentDataContainer().set(markKey, PersistentDataType.BYTE, mark);
            return;
        }
        // A beam bursts only for a wand (Sunfire): a bow with the Laser Rune shoots no arrow, so no burst.
        boolean wand = items.of(event.copy().weapon())
                .flatMap(items::toolStats)
                .filter(stats -> stats.kind() == ToolKind.WAND)
                .isPresent();
        if (!wand) {
            return;
        }
        List<Location> hits = event.hits().stream().map(Mob::getLocation).toList();
        burst(event.owner(), landing(event.muzzle(), hits, event.end()), !event.copy().hitsAllMobs());
    }

    /** An arrow that passes through (cancelled hit) does not burst there. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLand(ProjectileHitEvent event) {
        if (!(event.getEntity() instanceof AbstractArrow arrow)
                || !arrow.getPersistentDataContainer().has(markKey)
                || !(arrow.getShooter() instanceof Player player)) {
            return;
        }
        Byte mark = arrow.getPersistentDataContainer().get(markKey, PersistentDataType.BYTE);
        // One burst per arrow, even if it is hit twice (a pierce).
        arrow.getPersistentDataContainer().remove(markKey);
        burst(player, event.getHitEntity() != null ? event.getHitEntity().getLocation() : arrow.getLocation(),
                mark != null && mark == COPY_MARK);
    }

    /**
     * A wand (Sunfire): the laser shoots no arrow, so the burst is where each beam lands. Beams that land on the same
     * spot (Multishot) burst once: fire does not stack.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWandShot(WandShotEvent event) {
        Player player = event.player();
        if (Stacking.total(EFFECT_ID, effects.tool(player)) <= 0) {
            return;
        }
        Location eye = player.getEyeLocation();
        List<Location> landings = event.beams().stream()
                .map(beam -> landing(eye, beam.hits().stream().map(Mob::getLocation).toList(), beam.end()))
                .toList();
        spots(landings).forEach(at -> burst(player, at, false));
    }

    /** {@code landings} without the ones within a block of an earlier one. Pure. */
    static List<Location> spots(List<Location> landings) {
        List<Location> spots = new ArrayList<>();
        for (Location at : landings) {
            if (spots.stream().noneMatch(spot -> spot.distanceSquared(at) <= 1)) {
                spots.add(at);
            }
        }
        return spots;
    }

    /** The first mob on the beam (the closest one to the eyes), else where the beam stops. Pure. */
    static Location landing(Location eye, List<Location> hits, Location end) {
        return hits.stream().min(Comparator.comparingDouble(eye::distanceSquared)).orElse(end);
    }

    /** Sets every mob within the radius of {@code at} on fire (only the hostile ones when {@code hostileOnly}). */
    void burst(Player player, Location at, boolean hostileOnly) {
        EffectUsedEvent.fire(player, EFFECT_ID, at, List.of(), radius);
        List<Mob> burned = at.getWorld().getNearbyEntities(at, radius, radius, radius).stream()
                .filter(LaserShot::isTarget)
                .filter(entity -> entity.getLocation().distanceSquared(at) <= radius * radius)
                .filter(entity -> !hostileOnly || ZapTargets.isTarget(entity))
                .map(entity -> (Mob) entity)
                .toList();
        for (Mob mob : burned) {
            mob.setFireTicks(Math.max(mob.getFireTicks(), burnTicks));
        }
        animate(player, at.clone());
    }

    /**
     * The fire zone look: rings grow from the landing spot to the full radius, then embers rise while the mobs burn.
     * Each step is one {@link EffectUsedEvent} (the looks are presets); a few delayed steps, no repeating task.
     */
    private void animate(Player player, Location at) {
        for (int ring = 1; ring <= rings; ring++) {
            double ringRadius = radius * ring / rings;
            step((ring - 1) * ringInterval, player, RING_EFFECT_ID, at, ringRadius);
        }
        for (int tick = emberInterval; tick < burnTicks; tick += emberInterval) {
            step(tick, player, EMBERS_EFFECT_ID, at, radius);
        }
    }

    private void step(int delay, Player player, String effectId, Location at, double stepRadius) {
        if (delay <= 0) {
            EffectUsedEvent.fire(player, effectId, at, List.of(), stepRadius);
            return;
        }
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                EffectUsedEvent.fire(player, effectId, at, List.of(), stepRadius);
            }
        }, delay);
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.agility.Mounts;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * While a player steers a mount, their movement Runes change the mount (docs/jobs/agility.md, "On a mount"):
 * Swiftness, Moon Jump, Auto-step, Soul Speed and Frost Walker. Feather Falling is damage, so it is in
 * {@code gameplay.playerrunes.ProtectionListener}. There is no mount Rune.
 *
 * <p>Every bonus is a transient {@link AttributeLayers} layer on the mount, set again from a Heartbeat. This class
 * remembers which mount each player changed, and removes the layers as soon as the player is off it.
 */
final class MountRunes implements Listener {

    private final ActiveEffects effects;
    private final AttributeLayers layers;
    private final int frostWalkerBaseRadius;
    /** Per player: the mount that carries their layers. */
    private final Map<UUID, LivingEntity> mounts = new HashMap<>();

    MountRunes(ActiveEffects effects, AttributeLayers layers, int frostWalkerBaseRadius) {
        this.effects = effects;
        this.layers = layers;
        this.frostWalkerBaseRadius = frostWalkerBaseRadius;
    }

    /** One beat: cleans the mount the player left, then gives the one they steer their Runes. */
    void beat(Player player) {
        LivingEntity mount = Mounts.steeredBy(player).orElse(null);
        LivingEntity changed = mounts.get(player.getUniqueId());
        if (changed != null && !changed.equals(mount)) {
            release(player);
        }
        if (mount == null) {
            return;
        }
        mounts.put(player.getUniqueId(), mount);
        apply(mount, effects.sources(player));
    }

    private void apply(LivingEntity mount, List<Stacking.Source> sources) {
        double speed = Math.max(0, Stacking.total(PlayerRuneIds.SWIFTNESS, sources)) / 100;
        layers.set(mount, Attribute.MOVEMENT_SPEED, PlayerRuneIds.SWIFTNESS, speed, Operation.MULTIPLY_SCALAR_1);
        // A Happy Ghast flies with its flying speed. Other mounts have none, so nothing happens there.
        layers.set(mount, Attribute.FLYING_SPEED, PlayerRuneIds.SWIFTNESS, speed, Operation.MULTIPLY_SCALAR_1);

        double gravity = Math.max(0, Stacking.total(MoonJump.ID, sources)) / 100;
        layers.set(mount, Attribute.GRAVITY, MoonJump.ID, -gravity, Operation.MULTIPLY_SCALAR_1);

        double step = AutoStep.highest(sources);
        if (step > 0) {
            layers.raiseTo(mount, Attribute.STEP_HEIGHT, AutoStep.ID, step);
        } else {
            layers.clear(mount, Attribute.STEP_HEIGHT, AutoStep.ID);
        }

        // Like on foot, only while standing on a soul block.
        double soul = MovementRunes.onSoulBlock(mount)
                ? Math.max(0, Stacking.total(MovementRunes.SOUL_SPEED, sources)) / 100
                : 0;
        layers.set(mount, Attribute.MOVEMENT_EFFICIENCY, MovementRunes.SOUL_SPEED, soul, Operation.ADD_NUMBER);

        int frost = (int) Math.round(Stacking.total(FrostWalkerModule.ID, sources));
        if (frost > 0 && mount.isOnGround()) {
            FrostWalkerListener.freezeAround(mount.getLocation(), frostWalkerBaseRadius + frost);
        }
    }

    /** Puts the mount {@code player} changed back to normal. */
    void release(Player player) {
        LivingEntity mount = mounts.remove(player.getUniqueId());
        if (mount != null) {
            clear(mount);
        }
    }

    /** Puts every changed mount back to normal (shutdown). */
    void releaseAll() {
        mounts.values().forEach(this::clear);
        mounts.clear();
    }

    private void clear(LivingEntity mount) {
        layers.clear(mount, Attribute.MOVEMENT_SPEED, PlayerRuneIds.SWIFTNESS);
        layers.clear(mount, Attribute.FLYING_SPEED, PlayerRuneIds.SWIFTNESS);
        layers.clear(mount, Attribute.GRAVITY, MoonJump.ID);
        layers.clear(mount, Attribute.STEP_HEIGHT, AutoStep.ID);
        layers.clear(mount, Attribute.MOVEMENT_EFFICIENCY, MovementRunes.SOUL_SPEED);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDismount(EntityDismountEvent event) {
        if (event.getEntity() instanceof Player player) {
            release(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        release(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        release(event.getPlayer());
    }
}

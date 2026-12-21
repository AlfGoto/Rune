package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Color;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Scoped Bow (docs/jobs/combat-archery.md): while the player draws it, the view zooms and the mob they aim at glows
 * (up to the Trait's range; a wall blocks the aim, but the glow shows through walls), for that player only. The Trait
 * effect {@code scope} is the range.
 *
 * <p>Zoom (small decision): the client narrows the field of view when the movement speed is lower, so drawing adds a
 * slow layer on the movement speed ({@link AttributeLayers}). The glow is a glowing block display the size of the mob
 * ({@link PrivateDisplays}), moved to the mob every beat.
 */
final class ScopeListener implements Listener {

    static final String EFFECT = "scope";
    private static final String LAYER = "scoped_zoom";

    private final PrivateDisplays displays;
    private final AttributeLayers layers;
    private final double zoomSlow;
    private final Map<UUID, Glow> glows = new HashMap<>();
    private final Map<UUID, Player> zoomed = new HashMap<>();

    private record Glow(UUID target, PrivateDisplays.Shown<BlockDisplay> display) {}

    ScopeListener(Plugin plugin, PrivateDisplays displays, double zoomSlow) {
        this.displays = displays;
        this.layers = new AttributeLayers(plugin);
        this.zoomSlow = Math.max(0, Math.min(0.9, zoomSlow));
    }

    /** One beat for a player (every 2 ticks). */
    void tick(Player player, ActiveEffects effects) {
        double range = player.isHandRaised() && player.getHandRaised() == EquipmentSlot.HAND
                ? Stacking.total(EFFECT, effects.tool(player)) : 0;
        if (range <= 0) {
            stop(player);
            return;
        }
        if (zoomed.putIfAbsent(player.getUniqueId(), player) == null) {
            layers.set(player, Attribute.MOVEMENT_SPEED, LAYER, -zoomSlow,
                    AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        }
        Mob target = aimedMob(player, range);
        UUID id = player.getUniqueId();
        if (target == null) {
            dropGlow(id);
            return;
        }
        Glow glow = glows.get(id);
        if (glow != null && glow.target().equals(target.getUniqueId()) && !glow.display().isRemoved()) {
            glow.display().entity().teleport(target.getLocation());
            return;
        }
        dropGlow(id);
        glows.put(id, new Glow(target.getUniqueId(), show(player, target)));
    }

    private static Mob aimedMob(Player player, double range) {
        RayTraceResult hit = player.getWorld().rayTrace(player.getEyeLocation(),
                player.getEyeLocation().getDirection(), range, FluidCollisionMode.NEVER, true, 0.2,
                e -> e instanceof Mob && !IgnoredMobs.isIgnored(e));
        Entity entity = hit == null ? null : hit.getHitEntity();
        return entity instanceof Mob mob && mob.isValid() ? mob : null;
    }

    private PrivateDisplays.Shown<BlockDisplay> show(Player player, Mob mob) {
        float width = (float) mob.getWidth();
        float height = (float) mob.getHeight();
        return displays.showBlock(player, mob.getLocation(), Material.WHITE_STAINED_GLASS.createBlockData(), d -> {
            d.setTransformation(new Transformation(new Vector3f(-width / 2, 0, -width / 2), new Quaternionf(),
                    new Vector3f(width, height, width), new Quaternionf()));
            d.setGlowing(true);
            d.setGlowColorOverride(Color.fromRGB(0xFFD24A));
            d.setTeleportDuration(2);
        });
    }

    private void dropGlow(UUID id) {
        Glow glow = glows.remove(id);
        if (glow != null) {
            glow.display().remove();
        }
    }

    private void stop(Player player) {
        dropGlow(player.getUniqueId());
        if (zoomed.remove(player.getUniqueId()) != null) {
            layers.clear(player, Attribute.MOVEMENT_SPEED, LAYER);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        stop(event.getPlayer());
    }

    /** Plugin stop: remove every glow and zoom. */
    void clear() {
        for (Player player : List.copyOf(zoomed.values())) {
            stop(player);
        }
        for (UUID id : List.copyOf(glows.keySet())) {
            dropGlow(id);
        }
    }
}

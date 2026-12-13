package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.text.Text;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Display;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Life Sight (docs/player-runes.md, D29): a health line like {@code ❤ 14 / 20} above hostile mobs and other
 * players, seen only by the wearer. Range = the stacked value of the effect (8 / 16 / 24 / 32 blocks).
 *
 * <p>Each line is a {@link PrivateDisplays} text display riding the target, so it follows without a per-tick move.
 * {@link #tick} runs from the Heartbeat: it adds lines in range, updates changed text and removes the rest.
 */
public final class LifeSight implements Listener {

    /** Height of the line above the passenger point of the target. */
    private static final float LIFT = 0.35f;

    private final ActiveEffects effects;
    private final PrivateDisplays displays;
    private final Map<UUID, Map<UUID, Bar>> bars = new HashMap<>();

    private record Bar(PrivateDisplays.Shown<TextDisplay> shown, int health, int max) {}

    public LifeSight(ActiveEffects effects, PrivateDisplays displays) {
        this.effects = effects;
        this.displays = displays;
    }

    /** True for what gets a line: hostile mobs and other players (not animals, villagers, the wearer). */
    static boolean showsBar(Entity target, Player wearer) {
        if (target.equals(wearer) || !(target instanceof LivingEntity living) || living.isDead()) {
            return false;
        }
        if (target instanceof Player other) {
            return other.getGameMode() != GameMode.SPECTATOR;
        }
        return target instanceof Enemy;
    }

    /** Lang key of the line ({@code ❤ %s / %s}). */
    static final String LINE_KEY = "rune.life_sight.line";

    /** The line: a red heart, then {@code health / max} in white. */
    static Component line(int health, int max) {
        return Text.translatable(
                        LINE_KEY,
                        "❤ %s / %s",
                        Component.text(health, NamedTextColor.WHITE),
                        Component.text(max, NamedTextColor.WHITE))
                .color(NamedTextColor.RED);
    }

    /** Updates the lines of {@code player}: the range is the stacked Life Sight value (0 = none). */
    public void tick(Player player) {
        double range = effects.total(player, PlayerRuneIds.LIFE_SIGHT);
        if (range <= 0) {
            clear(player.getUniqueId());
            return;
        }
        Map<UUID, Bar> mine = bars.computeIfAbsent(player.getUniqueId(), k -> new HashMap<>());
        Set<UUID> seen = new HashSet<>();
        for (Entity near : player.getNearbyEntities(range, range, range)) {
            if (!showsBar(near, player) || near.getLocation().distanceSquared(player.getLocation()) > range * range) {
                continue;
            }
            LivingEntity target = (LivingEntity) near;
            seen.add(target.getUniqueId());
            show(player, mine, target);
        }
        for (Iterator<Map.Entry<UUID, Bar>> it = mine.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Bar> entry = it.next();
            if (!seen.contains(entry.getKey())) {
                entry.getValue().shown().remove();
                it.remove();
            }
        }
        if (mine.isEmpty()) {
            bars.remove(player.getUniqueId());
        }
    }

    private void show(Player player, Map<UUID, Bar> mine, LivingEntity target) {
        int health = (int) Math.ceil(target.getHealth());
        AttributeInstance maxAttribute = target.getAttribute(Attribute.MAX_HEALTH);
        int max = (int) Math.ceil(maxAttribute == null ? target.getHealth() : maxAttribute.getValue());
        Bar old = mine.get(target.getUniqueId());
        if (old != null
                && !old.shown().isRemoved()
                && old.shown().entity().isValid()
                && target.getPassengers().contains(old.shown().entity())) {
            if (old.health() != health || old.max() != max) {
                old.shown().entity().text(line(health, max));
                mine.put(target.getUniqueId(), new Bar(old.shown(), health, max));
            }
            return;
        }
        if (old != null) {
            old.shown().remove(); // lost its ride (teleport, dimension change): make a new one
        }
        PrivateDisplays.Shown<TextDisplay> shown = displays.showTextOn(player, target, line(health, max), d -> {
            d.setBillboard(Display.Billboard.CENTER);
            d.setSeeThrough(false);
            d.setShadowed(true);
            d.setTransformation(new Transformation(
                    new Vector3f(0, LIFT, 0), new Quaternionf(), new Vector3f(1, 1, 1), new Quaternionf()));
        });
        mine.put(target.getUniqueId(), new Bar(shown, health, max));
    }

    private void clear(UUID playerId) {
        Map<UUID, Bar> mine = bars.remove(playerId);
        if (mine != null) {
            mine.values().forEach(bar -> bar.shown().remove());
        }
    }

    /** Removes every line of every player (plugin stop). */
    public void clearAll() {
        Set.copyOf(bars.keySet()).forEach(this::clear);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        clear(event.getPlayer().getUniqueId());
    }
}

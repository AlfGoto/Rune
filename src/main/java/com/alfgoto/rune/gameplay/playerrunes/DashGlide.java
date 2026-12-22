package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The Dash Rune while gliding (docs/jobs/agility.md): Space fires a rocket boost, with no rocket used. It shares
 * the cooldown of the Dash on foot.
 *
 * <p>The boost is a plain rocket with no firework effect (so no damage), from {@link Player#fireworkBoost}. A
 * stronger boost also sets the velocity along the look, on every tick the rocket lives ({@link #tick}).
 *
 * <p>No boost during a launch ({@link Launches}).
 *
 * <p>The client sends "open the wings" before the key press that did it, so that press already looks like a
 * gliding one: a press right after the wings open does nothing.
 */
public final class DashGlide implements Listener {

    /** The id of the look (a preset), not an effect of its own. */
    private static final String LOOK = "dash_glide";

    /** A boost faster than a normal rocket, while its rocket lives. */
    private record Boost(Firework rocket, double speed) {}

    private final ActiveEffects effects;
    private final CooldownService cooldowns;
    private final DashRune.Settings settings;
    private final Launches launches;
    /** When the wings of a player last opened, in ticks lived. */
    private final Map<UUID, Integer> openedAt = new HashMap<>();
    private final Map<UUID, Boost> boosts = new HashMap<>();

    public DashGlide(
            ActiveEffects effects, CooldownService cooldowns, DashRune.Settings settings, Launches launches) {
        this.effects = effects;
        this.cooldowns = cooldowns;
        this.settings = settings;
        this.launches = launches;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (event.isGliding() && event.getEntity() instanceof Player player) {
            openedAt.put(player.getUniqueId(), player.getTicksLived());
        }
    }

    @EventHandler
    public void onJump(JumpPressEvent event) {
        Player player = event.player();
        // No Dash while sneaking, as on foot.
        if (event.where() != JumpPressEvent.Where.GLIDING || event.sneakSeconds() > 0 || justOpened(player)
                || launches.climbing(player)) {
            return;
        }
        List<Stacking.Source> sources = effects.sources(player);
        double boost = settings.boost(sources);
        if (boost <= 0 || cooldowns.blocked(player, PlayerRuneIds.DASH, ItemStack.empty())) {
            return;
        }
        Firework rocket = player.fireworkBoost(ItemStack.of(Material.FIREWORK_ROCKET));
        if (rocket == null) {
            return;
        }
        cooldowns.start(player, PlayerRuneIds.DASH, settings.shortestCooldown(sources), settings.minCooldown());
        EffectUsedEvent.fire(player, LOOK, player.getLocation(), List.of(), 0);
        if (boost > 1) {
            boosts.put(player.getUniqueId(), new Boost(rocket, boost * settings.rocketSpeed()));
        }
    }

    /** One tick: keeps a fast boost going until its rocket is gone or the wings close. */
    public void tick(Player player) {
        Boost boost = boosts.get(player.getUniqueId());
        if (boost == null) {
            return;
        }
        if (!player.isGliding() || !boost.rocket().isValid()) {
            boosts.remove(player.getUniqueId());
            return;
        }
        player.setVelocity(player.getLocation().getDirection().multiply(boost.speed()));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        openedAt.remove(event.getPlayer().getUniqueId());
        boosts.remove(event.getPlayer().getUniqueId());
    }

    private boolean justOpened(Player player) {
        Integer opened = openedAt.get(player.getUniqueId());
        if (opened == null) {
            return false;
        }
        // Ticks lived start again after a death: an older glide never counts.
        int since = player.getTicksLived() - opened;
        return since >= 0 && since <= settings.glideDelayTicks();
    }
}

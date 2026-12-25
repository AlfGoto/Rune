package com.alfgoto.rune.gameplay.playerrunes;

import com.alfgoto.rune.foundations.input.JumpPressEvent;
import com.alfgoto.rune.gameplay.agility.GlideSpeed;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Echoes;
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
 * <p>The boost is a plain rocket with no firework effect (so no damage), from {@link Player#fireworkBoost}. Its
 * speed (stronger boost, speed bonus of the player) is the job of {@link GlideSpeed}, the only thing that sets the
 * velocity of a glider.
 *
 * <p>No boost during a launch ({@link Launches}).
 *
 * <p>The client sends "open the wings" before the key press that did it, so that press already looks like a
 * gliding one: a press right after the wings open does nothing.
 */
public final class DashGlide implements Listener {

    /** The id of the look (a preset), not an effect of its own. */
    private static final String LOOK = "dash_glide";

    private final ActiveEffects effects;
    private final CooldownService cooldowns;
    private final DashRune.Settings settings;
    private final GlideSpeed glideSpeed;
    private final Launches launches;
    private final Echoes echoes;
    /** When the wings of a player last opened, in ticks lived. */
    private final Map<UUID, Integer> openedAt = new HashMap<>();

    public DashGlide(
            ActiveEffects effects,
            CooldownService cooldowns,
            DashRune.Settings settings,
            GlideSpeed glideSpeed,
            Launches launches,
            Echoes echoes) {
        this.echoes = echoes;
        this.effects = effects;
        this.cooldowns = cooldowns;
        this.settings = settings;
        this.glideSpeed = glideSpeed;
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
        if (!boost(player, boost)) {
            return;
        }
        cooldowns.start(player, PlayerRuneIds.DASH, settings.shortestCooldown(sources), settings.minCooldown());
        // The echo is a second boost, if the player still glides.
        echoes.fired(player, () -> player.isGliding() && boost(player, boost));
    }

    /** The boost itself, with no cooldown: the first use and its echo. */
    private boolean boost(Player player, double boost) {
        Firework rocket = player.fireworkBoost(ItemStack.of(Material.FIREWORK_ROCKET));
        if (rocket == null) {
            return false;
        }
        EffectUsedEvent.fire(player, LOOK, player.getLocation(), List.of(), 0);
        glideSpeed.rocket(player, rocket, boost);
        return true;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        openedAt.remove(event.getPlayer().getUniqueId());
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

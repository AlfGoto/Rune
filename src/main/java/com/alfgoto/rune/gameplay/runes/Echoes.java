package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * The Echo Rune (docs/player-runes/echo.md): every trigger of an Active Rune calls {@link #fired} right after the
 * Rune really fired. A player with Echo gets {@code again} once more, {@code delayTicks} later, for free. Without
 * Echo nothing happens. See docs/services/echoes.md.
 *
 * <p>{@code again} is the Rune's own action, with no cooldown check, no cooldown start and no call to this class, so
 * an echo never echoes itself. It says whether it did something (then the Echo look plays). The echo is dropped on
 * death, quit and world change.
 */
public final class Echoes implements Listener {

    /** Rune id of Echo, and the effect id of its look. */
    public static final String ID = "echo";

    /** No Echo for anyone: for tests of a trigger. */
    public static final Echoes NONE = new Echoes(player -> false, 1);

    private static final class Waiting {
        final BooleanSupplier stillRunning;
        final BooleanSupplier again;
        int ticksLeft;

        Waiting(BooleanSupplier stillRunning, BooleanSupplier again, int ticksLeft) {
            this.stillRunning = stillRunning;
            this.again = again;
            this.ticksLeft = ticksLeft;
        }
    }

    private final Predicate<Player> hasEcho;
    private final int delayTicks;
    private final Map<UUID, List<Waiting>> waiting = new HashMap<>();

    public Echoes(Predicate<Player> hasEcho, int delayTicks) {
        this.hasEcho = hasEcho;
        this.delayTicks = Math.max(1, delayTicks);
    }

    /** The Rune fired and lasts no time: {@code again} runs one delay later. */
    public void fired(Player player, BooleanSupplier again) {
        fired(player, () -> false, again);
    }

    /** The Rune fired: {@code again} runs one delay after {@code stillRunning} turns false. */
    public void fired(Player player, BooleanSupplier stillRunning, BooleanSupplier again) {
        if (hasEcho.test(player)) {
            waiting.computeIfAbsent(player.getUniqueId(), id -> new ArrayList<>())
                    .add(new Waiting(stillRunning, again, delayTicks));
        }
    }

    /** Once per tick for each online player. */
    public void tick(Player player) {
        List<Waiting> echoes = waiting.get(player.getUniqueId());
        if (echoes == null) {
            return;
        }
        for (Waiting echo : List.copyOf(echoes)) {
            if (echo.stillRunning.getAsBoolean()) {
                echo.ticksLeft = delayTicks;
            } else if (--echo.ticksLeft <= 0) {
                echoes.remove(echo);
                if (echo.again.getAsBoolean()) {
                    EffectUsedEvent.fire(player, ID, player.getLocation(), List.of(), 0);
                }
            }
        }
        if (echoes.isEmpty()) {
            waiting.remove(player.getUniqueId(), echoes);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        waiting.remove(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        waiting.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        waiting.remove(event.getPlayer().getUniqueId());
    }
}

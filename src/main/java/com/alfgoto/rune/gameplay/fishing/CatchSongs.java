package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BinaryOperator;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * When the catch songs play ({@code docs/jobs/fishing/catch-songs.md}). It only fires {@link EffectUsedEvent}s:
 * {@link #BITE} again and again while the player can reel in, {@link #CATCH} + Rarity id once per reel-in. The notes
 * are in {@code visuals.feedback}.
 */
final class CatchSongs implements Listener {

    static final String BITE = "fishing_bite";
    static final String CATCH = "fishing_catch_";

    /** A bite lasts 1 to 2 s: the song never goes past this, even if the game never says the bite ended. */
    private static final int MAX_BITE_TICKS = 100;

    private static final BinaryOperator<FishingCatchEvent> BEST =
            (a, b) -> b.drop().rarity().compareTo(a.drop().rarity()) > 0 ? b : a;

    private static final class Bite {
        private final FishHook hook;
        private int ticks;

        private Bite(FishHook hook) {
            this.hook = hook;
        }
    }

    private final int interval;
    private final Map<UUID, Bite> bites = new HashMap<>();
    /** The best catch of this tick, per player: several catches at once play one song. */
    private final Map<UUID, FishingCatchEvent> catches = new HashMap<>();

    /** {@code interval} = ticks between two notes of the bite song. */
    CatchSongs(int interval) {
        this.interval = Math.max(1, interval);
    }

    // MONITOR: FishingBiteListener has already cancelled the bites outside a Fishing Spot.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        if (event.getState() == PlayerFishEvent.State.BITE) {
            bites.put(player.getUniqueId(), new Bite(event.getHook()));
            note(player, event.getHook());
        } else {
            // Reeled in, too late (FAILED_ATTEMPT) or a new cast: the bite is over.
            bites.remove(player.getUniqueId());
        }
    }

    @EventHandler
    public void onCatch(FishingCatchEvent event) {
        catches.merge(event.getPlayer().getUniqueId(), event, BEST);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        bites.remove(event.getPlayer().getUniqueId());
        catches.remove(event.getPlayer().getUniqueId());
    }

    /** Every tick, for each online player. */
    void beat(Player player) {
        FishingCatchEvent caught = catches.remove(player.getUniqueId());
        if (caught != null) {
            EffectUsedEvent.fire(
                    player, CATCH + caught.drop().rarity().id(), caught.bobber(), List.of(), 0);
        }
        Bite bite = bites.get(player.getUniqueId());
        if (bite == null) {
            return;
        }
        // An invalid hook: the line was removed (rod put away, player too far).
        if (!bite.hook.isValid() || ++bite.ticks >= MAX_BITE_TICKS) {
            bites.remove(player.getUniqueId());
        } else if (bite.ticks % interval == 0) {
            note(player, bite.hook);
        }
    }

    private static void note(Player player, FishHook hook) {
        EffectUsedEvent.fire(player, BITE, hook.getLocation(), List.of(), 0);
    }
}

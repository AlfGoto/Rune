package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.EffectBinding;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Installed;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Runs Active Runes. A right-click (in air or on a block) with a Rune Tool triggers every Active Rune of its
 * Loadout, in any slot (there are no Active Slots). Each has its own cooldown: one that is recharging is skipped,
 * the others still fire. Right-clicks on interactable blocks or with a usable off-hand item never reach here (see
 * {@code Triggers}).
 *
 * <p>The cooldown is per player and per Rune, so moving the Rune to another tool does not skip it. It is kept
 * in memory: it resets when the server restarts or the player leaves. It starts only when the Effect ran (all
 * its Conditions passed).
 */
public final class ActiveRunes implements Listener {

    private final ToolLoadout loadout;
    private final Predicate<ItemStack> broken;
    private final LongSupplier millis;
    private final Map<UUID, Map<String, Long>> readyAt = new HashMap<>();
    private final List<ActiveRuneListener> listeners = new CopyOnWriteArrayList<>();

    /** {@code broken} tells whether a tool is Broken: a Broken tool never triggers its Active Runes. */
    public ActiveRunes(ToolLoadout loadout, Predicate<ItemStack> broken) {
        this(loadout, broken, System::currentTimeMillis);
    }

    /** {@code millis} is the clock, so tests can move time. */
    ActiveRunes(ToolLoadout loadout, Predicate<ItemStack> broken, LongSupplier millis) {
        this.loadout = loadout;
        this.broken = broken;
        this.millis = millis;
    }

    public void addListener(ActiveRuneListener listener) {
        listeners.add(listener);
    }

    /** Seconds left before {@code rune} can be used again by {@code player}, or 0 when it is ready. */
    public double secondsLeft(UUID player, Rune rune) {
        Map<String, Long> cooldowns = readyAt.get(player);
        Long ready = cooldowns == null ? null : cooldowns.get(rune.id());
        if (ready == null) {
            return 0;
        }
        long left = ready - millis.getAsLong();
        if (left <= 0) {
            cooldowns.remove(rune.id());
            return 0;
        }
        return left / 1000.0;
    }

    /** The Active Runes installed on {@code tool}, in slot order. Every one fires on a right-click, in any slot. */
    public List<Installed> activeRunes(ItemStack tool) {
        return loadout.installed(tool).stream().filter(entry -> entry.rune().isActive()).toList();
    }

    /** True when a right-click with {@code tool} would trigger an Active Rune (so not Broken, one installed). */
    public boolean hasActiveRune(ItemStack tool) {
        return !broken.test(tool) && !activeRunes(tool).isEmpty();
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onClick(RuneClickEvent event) {
        if (broken.test(event.item())) {
            return;
        }
        List<ActiveRuneListener.Used> used = new ArrayList<>();
        List<ActiveRuneListener.Recharging> recharging = new ArrayList<>();
        for (Installed installed : activeRunes(event.item())) {
            use(event, installed.rune(), installed.rank(), used, recharging);
        }
        if (!used.isEmpty() || !recharging.isEmpty()) {
            listeners.forEach(l -> l.onClick(event.player(), used, recharging));
        }
    }

    /** One Rune: a cooldown skips only this one, the others of the tool still fire. */
    @SuppressWarnings("unchecked")
    private void use(
            RuneClickEvent event,
            Rune rune,
            int rank,
            List<ActiveRuneListener.Used> used,
            List<ActiveRuneListener.Recharging> recharging) {
        double left = secondsLeft(event.player().getUniqueId(), rune);
        if (left > 0) {
            recharging.add(new ActiveRuneListener.Recharging(rune, left));
            return;
        }
        // An Active Rune always has a click Effect: Rune checks it when it is built.
        EffectBinding<RuneClickEvent> binding = (EffectBinding<RuneClickEvent>) rune.effect();
        if (!binding.run(event, rank)) {
            return;
        }
        double seconds = rune.cooldownSeconds(rank);
        if (seconds > 0) {
            readyAt.computeIfAbsent(event.player().getUniqueId(), id -> new HashMap<>())
                    .put(rune.id(), millis.getAsLong() + Math.round(seconds * 1000));
        }
        used.add(new ActiveRuneListener.Used(rune, seconds));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        readyAt.remove(event.getPlayer().getUniqueId());
    }
}

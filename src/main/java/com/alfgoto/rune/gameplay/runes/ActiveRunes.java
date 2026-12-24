package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.EffectBinding;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Installed;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Runs Active Runes. A right-click (in air or on a block) with a Rune Tool triggers every Active Rune of its
 * Loadout, in any slot (there are no Active Slots). Each has its own cooldown: one that is recharging is skipped,
 * the others still fire. Right-clicks on interactable blocks or with a usable off-hand item never reach here (see
 * {@code Triggers}).
 *
 * <p>The cooldown is per player and per Rune, so moving the Rune to another tool does not skip it. It lives in
 * the {@link CooldownService}. It starts only when the Effect ran (all
 * its Conditions passed).
 */
public final class ActiveRunes implements Listener {

    private final ToolLoadout loadout;
    private final Predicate<ItemStack> broken;
    private final CooldownService cooldowns;
    private final List<ActiveRuneListener> listeners = new CopyOnWriteArrayList<>();

    /** {@code broken} tells whether a tool is Broken: a Broken tool never triggers its Active Runes. */
    public ActiveRunes(ToolLoadout loadout, Predicate<ItemStack> broken, CooldownService cooldowns) {
        this.loadout = loadout;
        this.broken = broken;
        this.cooldowns = cooldowns;
    }

    public void addListener(ActiveRuneListener listener) {
        listeners.add(listener);
    }

    /** Seconds left before {@code rune} can be used again by {@code player}, or 0 when it is ready. */
    public double secondsLeft(UUID player, Rune rune) {
        return cooldowns.remaining(player, rune.id());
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
        for (Installed installed : activeRunes(event.item())) {
            use(event, installed.rune(), installed.rank());
        }
        listeners.forEach(l -> l.onClickDone(event.player()));
    }

    /** One Rune: a cooldown skips only this one (action bar), the others of the tool still fire. */
    private void use(RuneClickEvent event, Rune rune, int rank) {
        double left = secondsLeft(event.player().getUniqueId(), rune);
        if (left > 0) {
            listeners.forEach(l -> l.onCooldown(event.player(), rune, left));
            return;
        }
        if (!run(event, rune, rank)) {
            return;
        }
        listeners.forEach(l -> l.onFired(event, rune, rank));
        double seconds = cooldowns.start(event.player(), rune.id(), rune.cooldownSeconds(rank));
        listeners.forEach(l -> l.onUsed(event.player(), rune, seconds));
    }

    /**
     * Runs {@code rune} once more for free (the Echo Rune): no cooldown is read or started and no listener hears
     * it, so it can never echo itself. A Broken tool does nothing.
     *
     * @return true if the Effect ran
     */
    public boolean fireFree(RuneClickEvent event, Rune rune, int rank) {
        return !broken.test(event.item()) && run(event, rune, rank);
    }

    /** An Active Rune always has a click Effect: Rune checks it when it is built. */
    @SuppressWarnings("unchecked")
    private boolean run(RuneClickEvent event, Rune rune, int rank) {
        return ((EffectBinding<RuneClickEvent>) rune.effect()).run(event, rank);
    }
}

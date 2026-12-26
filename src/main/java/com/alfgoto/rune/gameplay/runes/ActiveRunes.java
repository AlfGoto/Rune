package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.effects.EffectBinding;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Installed;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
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
    private Echoes echoes = Echoes.NONE;
    private ClickPrice price = ClickPrice.NONE;

    /** {@code broken} tells whether a tool is Broken: a Broken tool never triggers its Active Runes. */
    public ActiveRunes(ToolLoadout loadout, Predicate<ItemStack> broken, CooldownService cooldowns) {
        this.loadout = loadout;
        this.broken = broken;
        this.cooldowns = cooldowns;
    }

    public void addListener(ActiveRuneListener listener) {
        listeners.add(listener);
    }

    /** The Echo Rune's service: set once at start-up (it needs the active effects, which need this class). */
    public void echoWith(Echoes echoes) {
        this.echoes = echoes;
    }

    /** The Blood Price Rune's service: set once at start-up. */
    public void priceWith(ClickPrice price) {
        this.price = price;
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
        Player player = event.player();
        boolean priced = price.replacesCooldown(player);
        // Cannot pay or too fast: nothing fires, but a click that only turns off a running Rune is free, so it passes.
        boolean refused = priced && !price.mayClick(player);
        boolean fired = false;
        for (Installed installed : activeRunes(event.item())) {
            if (refused && !installed.rune().isRunning(player.getUniqueId())) {
                continue;
            }
            fired |= use(event, installed.rune(), installed.rank(), priced);
        }
        if (priced && fired) {
            price.charge(player);
        }
        listeners.forEach(l -> l.onClickDone(player));
    }

    /**
     * One Rune: a cooldown skips only this one (action bar), the others of the tool still fire. With a click
     * price (Blood Price) there is no cooldown. True when it fired anew (turning a running Rune off is not a use).
     */
    private boolean use(RuneClickEvent event, Rune rune, int rank, boolean priced) {
        Player player = event.player();
        double left = priced ? 0 : secondsLeft(player.getUniqueId(), rune);
        if (left > 0) {
            listeners.forEach(l -> l.onCooldown(player, rune, left));
            return false;
        }
        // A click on a Rune that still runs turns it off (Turret...): the player ended it, so no echo.
        boolean wasRunning = rune.isRunning(player.getUniqueId());
        if (!run(event, rune, rank)) {
            return false;
        }
        if (!priced) {
            double seconds = cooldowns.start(player, rune.id(), rune.cooldownSeconds(rank));
            listeners.forEach(l -> l.onUsed(player, rune, seconds));
        }
        if (!wasRunning) {
            echoes.fired(player, () -> rune.isRunning(player.getUniqueId()), () -> echo(event, rune));
        }
        return !wasRunning;
    }

    /**
     * The echo of a click (the Echo Rune): the Rune runs again, free, aimed where the player looks now. Lost if the
     * held tool is Broken or no longer has the Rune.
     */
    private boolean echo(RuneClickEvent event, Rune rune) {
        Player player = event.player();
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (broken.test(tool)) {
            return false;
        }
        return activeRunes(tool).stream()
                .filter(installed -> installed.rune().equals(rune))
                .findFirst()
                .filter(installed -> run(new RuneClickEvent(player, event.click(), tool), rune, installed.rank()))
                .isPresent();
    }

    /** An Active Rune always has a click Effect: Rune checks it when it is built. */
    @SuppressWarnings("unchecked")
    private static boolean run(RuneClickEvent event, Rune rune, int rank) {
        return ((EffectBinding<RuneClickEvent>) rune.effect()).run(event, rank);
    }
}

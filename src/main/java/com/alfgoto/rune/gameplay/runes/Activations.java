package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * The one pipeline of every active effect (docs/services/activations.md). One player input = one {@link #use} call,
 * with every {@link Activation} the input triggers. In this order:
 *
 * <ol>
 *   <li>{@link #mayFire}: a use that is recharging is skipped, the others still fire.
 *   <li>Fire: {@code run()}.
 *   <li>{@link #pay}, once per input: start the cooldown of each use that really fired.
 *   <li>Echo, for each use that really fired and was not just turned off.
 *   <li>One action bar message for the whole input.
 * </ol>
 *
 * The cooldown lives in {@link CooldownService}, the echo timer in {@link Echoes}. This class calls them.
 */
public final class Activations implements Listener {

    /** Gives the uses of the held item for a right-click. A tool's Active Runes, later the Relics. */
    public interface ClickSource {
        List<Activation> uses(RuneClickEvent event);
    }

    private final CooldownService cooldowns;
    private final List<ClickSource> clickSources = new CopyOnWriteArrayList<>();
    private final List<ActivationListener> listeners = new CopyOnWriteArrayList<>();
    private Echoes echoes = Echoes.NONE;

    public Activations(CooldownService cooldowns) {
        this.cooldowns = cooldowns;
    }

    public void addListener(ActivationListener listener) {
        listeners.add(listener);
    }

    public void addClickSource(ClickSource source) {
        clickSources.add(source);
    }

    /** The Echo Rune's service: set once at start-up (it needs the active effects). */
    public void echoWith(Echoes echoes) {
        this.echoes = echoes;
    }

    /** The only listener of right-click active effects: it collects every source, then makes one call. */
    @EventHandler(priority = EventPriority.NORMAL)
    public void onClick(RuneClickEvent event) {
        List<Activation> uses = new ArrayList<>();
        for (ClickSource source : clickSources) {
            uses.addAll(source.uses(event));
        }
        if (!uses.isEmpty()) {
            use(event.player(), uses);
        }
    }

    /** An input that triggers one active effect. */
    public void use(Player player, Activation activation) {
        use(player, List.of(activation));
    }

    /**
     * An effect that lasts has really ended (second click, time over, death, quit, world change...): its cooldown
     * counts from now, Recharge applied. The effect only says "I ended"; it never starts a cooldown itself.
     */
    public void ended(Player player, String key, double cooldownSeconds) {
        cooldowns.start(player, key, cooldownSeconds);
    }

    /** One player input and every active effect it triggers. */
    public void use(Player player, List<Activation> uses) {
        List<ActivationListener.Outcome> outcomes = new ArrayList<>();
        List<Activation> fired = new ArrayList<>();
        List<Boolean> turnedOff = new ArrayList<>();
        for (Activation use : uses) {
            double left = mayFire(player, use);
            if (left > 0) {
                outcomes.add(new ActivationListener.Outcome(use.name(), left, true));
                continue;
            }
            boolean wasRunning = use.stillRunning().getAsBoolean();
            if (use.run().getAsBoolean()) {
                fired.add(use);
                turnedOff.add(wasRunning);
            }
        }
        double[] seconds = pay(player, fired);
        for (int i = 0; i < fired.size(); i++) {
            Activation use = fired.get(i);
            if (!use.quiet()) {
                outcomes.add(new ActivationListener.Outcome(use.name(), seconds[i], false));
            }
            if (!turnedOff.get(i)) {
                echoes.fired(player, use.stillRunning(), use.again());
            }
        }
        if (!outcomes.isEmpty()) {
            listeners.forEach(l -> l.onInput(player, outcomes));
        }
    }

    /** Step 1, per use: the seconds left on its cooldown, 0 when it may fire. */
    private double mayFire(Player player, Activation use) {
        return cooldowns.remaining(player.getUniqueId(), use.key());
    }

    /** Step 3, once per input: starts the cooldown of each use that fired. Returns the seconds of each. */
    private double[] pay(Player player, List<Activation> fired) {
        double[] seconds = new double[fired.size()];
        for (int i = 0; i < fired.size(); i++) {
            Activation use = fired.get(i);
            if (use.cooldownSeconds() > 0) {
                seconds[i] = cooldowns.start(player, use.key(), use.cooldownSeconds(), use.floorSeconds());
            }
        }
        return seconds;
    }
}

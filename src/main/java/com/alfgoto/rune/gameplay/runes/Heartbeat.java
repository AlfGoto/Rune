package com.alfgoto.rune.gameplay.runes;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Player;

/**
 * One repeating task for every per-player timer (audit F9). A subscriber says how often it runs ({@code every}
 * ticks) and on which tick of that cycle ({@code phase}). Phases let one effect spread its work: four pieces of a
 * set zap 5 ticks apart with phases 0 / 5 / 10 / 15 on a 20-tick cycle (D19).
 *
 * <p>{@link #tick()} counts from 1. A subscriber runs when {@code count % every == phase % every}.
 */
public final class Heartbeat {

    /** What a subscriber does for one online player. */
    @FunctionalInterface
    public interface Beat {
        void run(Player player, ActiveEffects effects);
    }

    private static final Logger LOG = Logger.getLogger(Heartbeat.class.getName());

    private record Subscription(int every, int phase, Beat beat) {}

    private final Supplier<? extends Collection<? extends Player>> players;
    private final ActiveEffects effects;
    private final List<Subscription> subscriptions = new CopyOnWriteArrayList<>();
    private long count;

    private record ServerBeat(int every, Runnable beat) {}

    private final List<ServerBeat> serverBeats = new CopyOnWriteArrayList<>();

    public Heartbeat(Supplier<? extends Collection<? extends Player>> players, ActiveEffects effects) {
        this.players = players;
        this.effects = effects;
    }

    /** Runs {@code beat} for every online player every {@code every} ticks, on tick {@code phase} of the cycle. */
    public void every(int every, int phase, Beat beat) {
        if (every < 1) {
            throw new IllegalArgumentException("every must be at least 1 tick: " + every);
        }
        subscriptions.add(new Subscription(every, Math.floorMod(phase, every), beat));
    }

    /** Runs {@code beat} every {@code every} ticks, phase 0. */
    public void every(int every, Beat beat) {
        every(every, 0, beat);
    }

    /** Runs {@code beat} once (not per player) every {@code every} ticks, even with nobody online. */
    public void server(int every, Runnable beat) {
        if (every < 1) {
            throw new IllegalArgumentException("every must be at least 1 tick: " + every);
        }
        serverBeats.add(new ServerBeat(every, beat));
    }

    /** One tick: runs every subscriber that is due, for every online player. */
    public void tick() {
        count++;
        for (ServerBeat server : serverBeats) {
            if (count % server.every() != 0) {
                continue;
            }
            try {
                server.beat().run();
            } catch (RuntimeException e) {
                LOG.log(Level.SEVERE, "Heartbeat server beat failed", e);
            }
        }
        Collection<? extends Player> online = null;
        for (Subscription sub : subscriptions) {
            if (count % sub.every() != sub.phase()) {
                continue;
            }
            if (online == null) {
                online = List.copyOf(players.get());
            }
            for (Player player : online) {
                try {
                    sub.beat().run(player, effects);
                } catch (RuntimeException e) {
                    LOG.log(Level.SEVERE, "Heartbeat beat failed for " + player.getName(), e);
                }
            }
        }
    }
}

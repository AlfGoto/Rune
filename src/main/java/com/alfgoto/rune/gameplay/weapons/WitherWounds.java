package com.alfgoto.rune.gameplay.weapons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * The bookkeeping of Wither (docs/jobs/combat-archery.md, Q9/Q40), pure maths. A hit adds one wound to a mob:
 * {@code total} damage spread evenly over {@code seconds}. Wounds stack: each one keeps its own clock. {@link #tick}
 * is one second: it adds up what every wound deals this second and ends the wounds that are done.
 *
 * @param <K> how a mob is identified
 */
public final class WitherWounds<K> {

    private static final class Wound {
        final double perSecond;
        int secondsLeft;

        Wound(double perSecond, int secondsLeft) {
            this.perSecond = perSecond;
            this.secondsLeft = secondsLeft;
        }
    }

    private final Map<K, List<Wound>> wounds = new HashMap<>();

    /** Adds a wound: {@code total} damage over {@code seconds}. Nothing happens when either is not positive. */
    public void add(K mob, double total, int seconds) {
        if (total <= 0 || seconds <= 0) {
            return;
        }
        wounds.computeIfAbsent(mob, key -> new ArrayList<>()).add(new Wound(total / seconds, seconds));
    }

    /**
     * One second passes: gives {@code (mob, damage)} for every withering mob, then ends the wounds that are done.
     * A mob with no wound left is forgotten.
     */
    public void tick(BiConsumer<K, Double> damage) {
        Map<K, Double> dealt = new HashMap<>();
        Iterator<Map.Entry<K, List<Wound>>> mobs = wounds.entrySet().iterator();
        while (mobs.hasNext()) {
            Map.Entry<K, List<Wound>> entry = mobs.next();
            double sum = 0;
            Iterator<Wound> list = entry.getValue().iterator();
            while (list.hasNext()) {
                Wound wound = list.next();
                sum += wound.perSecond;
                if (--wound.secondsLeft <= 0) {
                    list.remove();
                }
            }
            if (entry.getValue().isEmpty()) {
                mobs.remove();
            }
            dealt.put(entry.getKey(), sum);
        }
        dealt.forEach(damage);
    }

    /** Damage the mob takes next second (0 when it is not withering). */
    public double perSecond(K mob) {
        double sum = 0;
        for (Wound wound : wounds.getOrDefault(mob, List.of())) {
            sum += wound.perSecond;
        }
        return sum;
    }

    /** Stops the wither on a mob (it died or left). */
    public void remove(K mob) {
        wounds.remove(mob);
    }

    public boolean isEmpty() {
        return wounds.isEmpty();
    }

    public int mobCount() {
        return wounds.size();
    }

    /** Runs {@code action} on every withering mob (a copy of the list: the action may call {@link #remove}). */
    public void forEachMob(Consumer<K> action) {
        List.copyOf(wounds.keySet()).forEach(action);
    }

    public void clear() {
        wounds.clear();
    }
}

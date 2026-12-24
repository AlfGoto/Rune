package com.alfgoto.rune.foundations.attributes;

import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attributable;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.plugin.Plugin;

/**
 * The one owner of transient attribute modifiers. One layer = one modifier per (effect id, attribute).
 *
 * <p>Layers of the same operation compose the vanilla way: {@code MULTIPLY_SCALAR_1} layers multiply
 * ({@code base x (1 + a) x (1 + b) ...}), so Growth, Shrink and later Worm Form can all change SCALE at once,
 * and clearing one keeps the others. Each effect uses its own id, so features never overwrite each other.
 */
public final class AttributeLayers {

    private final Plugin plugin;

    public AttributeLayers(Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Sets the layer of {@code effectId} on {@code attribute}. An amount of 0 clears it. Does nothing when the
     * layer already has this amount and operation.
     */
    public void set(
            Attributable owner,
            Attribute attribute,
            String effectId,
            double amount,
            AttributeModifier.Operation operation) {
        AttributeInstance instance = owner.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        NamespacedKey key = key(effectId);
        AttributeModifier current = instance.getModifier(key);
        if (current != null && current.getAmount() == amount && current.getOperation() == operation) {
            return;
        }
        if (current != null) {
            instance.removeModifier(key);
        }
        if (amount != 0) {
            instance.addTransientModifier(new AttributeModifier(key, amount, operation));
        }
    }

    /**
     * Sets the layer of {@code effectId} so that {@code attribute} is at least {@code value}: the highest one counts,
     * it never adds up with the other sources. Only for attributes whose other layers are {@code ADD_NUMBER} (step
     * height). The other layers can change at any time, so call it again from a Heartbeat.
     */
    public void raiseTo(Attributable owner, Attribute attribute, String effectId, double value) {
        AttributeInstance instance = owner.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(key(effectId));
        double own = current == null ? 0 : current.getAmount();
        double amount = Math.max(0, value - (instance.getValue() - own));
        // Rounding noise must not send the attribute to the client again.
        if (Math.abs(amount - own) > 1e-6) {
            set(owner, attribute, effectId, amount, AttributeModifier.Operation.ADD_NUMBER);
        }
    }

    /**
     * The price of a curse: takes {@code percent}% of {@code attribute} away. It is applied last and multiplies the
     * result, so no other layer can erase it, and several curses multiply. It never takes the value under
     * {@code floor}. The other layers can change at any time, so call it again from a Heartbeat. 0% clears it.
     */
    public void cut(Attributable owner, Attribute attribute, String effectId, double percent, double floor) {
        AttributeInstance instance = owner.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(key(effectId));
        double own = current == null ? 0 : current.getAmount();
        double without = instance.getValue() / (1 + own);
        // Never all of it: the value without the cut must stay readable.
        double wanted = -Math.clamp(percent, 0, 99) / 100;
        double amount = without > floor ? Math.max(wanted, floor / without - 1) : 0;
        // Rounding noise must not send the attribute to the client again.
        if (Math.abs(amount - own) > 1e-6) {
            set(owner, attribute, effectId, amount, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        }
    }

    /** Removes the layer of {@code effectId} from {@code attribute}. The other layers stay. */
    public void clear(Attributable owner, Attribute attribute, String effectId) {
        AttributeInstance instance = owner.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(key(effectId));
        }
    }

    /** Whether {@code effectId} has a layer on {@code attribute}. */
    public boolean has(Attributable owner, Attribute attribute, String effectId) {
        AttributeInstance instance = owner.getAttribute(attribute);
        return instance != null && instance.getModifier(key(effectId)) != null;
    }

    /**
     * The bonus on {@code attribute} from every modifier that raises it, whoever set it (0.25 = +25% over the base
     * value). Modifiers that lower it never count, and neither does {@code ignored}.
     */
    public static double bonus(Attributable owner, Attribute attribute, NamespacedKey ignored) {
        AttributeInstance instance = owner.getAttribute(attribute);
        if (instance == null || instance.getBaseValue() <= 0) {
            return 0;
        }
        double added = 0;
        double scalar = 0;
        double multiplied = 1;
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (modifier.getAmount() <= 0 || modifier.getKey().equals(ignored)) {
                continue;
            }
            switch (modifier.getOperation()) {
                case ADD_NUMBER -> added += modifier.getAmount();
                case ADD_SCALAR -> scalar += modifier.getAmount();
                case MULTIPLY_SCALAR_1 -> multiplied *= 1 + modifier.getAmount();
            }
        }
        return (1 + added / instance.getBaseValue()) * (1 + scalar) * multiplied - 1;
    }

    private NamespacedKey key(String effectId) {
        return new NamespacedKey(plugin, effectId);
    }
}

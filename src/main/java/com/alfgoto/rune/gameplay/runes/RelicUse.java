package com.alfgoto.rune.gameplay.runes;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import java.util.function.BooleanSupplier;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;

/**
 * Builds the {@link Activation} of a Relic right-click (Harvest Moon, Fang Line, Fang Wave, Sandworm, Rift, Worldheart).
 * A Relic is a source of {@link Activations}: it never starts its own cooldown or echo. The name on the action bar
 * is the name of the item used.
 */
public final class RelicUse {

    private RelicUse() {}

    /** The use of a Relic: {@code run} is the click (it may tell why it did nothing), {@code again} is the echo. */
    public static Activation of(
            ItemRegistry items,
            ItemStack tool,
            String cooldownKey,
            double cooldownSeconds,
            BooleanSupplier run,
            BooleanSupplier again) {
        Component name = items.of(tool)
                .<Component>map(item -> Component.translatable(item.translationKey(), item.fallbackName()))
                .orElseThrow(() -> new IllegalArgumentException("Not a Rune item: " + cooldownKey));
        return Activation.of(cooldownKey, name, cooldownSeconds, run).withAgain(again);
    }
}

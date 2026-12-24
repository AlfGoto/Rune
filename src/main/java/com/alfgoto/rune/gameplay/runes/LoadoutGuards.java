package com.alfgoto.rune.gameplay.runes;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;

/** The list of {@link LoadoutGuard}s. A module adds its guard here; the first refusal wins. */
public final class LoadoutGuards {

    private final List<LoadoutGuard> guards = new CopyOnWriteArrayList<>();

    public void register(LoadoutGuard guard) {
        guards.add(guard);
    }

    /** Tells every guard that {@code rune} moved from one item to another. */
    public void carry(ItemStack from, ItemStack to, Rune rune) {
        guards.forEach(guard -> guard.carry(from, to, rune));
    }

    /** The message of the first guard that refuses {@code change}, or empty if allowed. Only losses are asked. */
    public Optional<Component> refusal(LoadoutChange change) {
        if (!change.isLoss()) {
            return Optional.empty();
        }
        for (LoadoutGuard guard : guards) {
            Optional<Component> refusal = guard.check(change);
            if (refusal.isPresent()) {
                return refusal;
            }
        }
        return Optional.empty();
    }
}

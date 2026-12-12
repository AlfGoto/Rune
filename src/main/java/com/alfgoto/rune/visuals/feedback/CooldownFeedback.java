package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.CooldownBlockedEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Shows "is recharging" in the action bar when a click Trait is refused by the Cooldown service. */
public final class CooldownFeedback implements Listener {

    private final ItemRegistry items;

    public CooldownFeedback(ItemRegistry items) {
        this.items = items;
    }

    @EventHandler
    public void onBlocked(CooldownBlockedEvent event) {
        items.of(event.tool()).ifPresent(item -> event.player().sendActionBar(Component.translatable(
                        "rune.feedback.active_cooldown",
                        "%s is recharging: %ss",
                        Component.translatable(item.translationKey(), item.fallbackName()),
                        Component.text(XpFeedback.format(Math.ceil(event.secondsLeft() * 10 - 1e-9) / 10)))
                .color(NamedTextColor.RED)));
    }
}

package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.CooldownBlockedEvent;
import com.alfgoto.rune.gameplay.runes.CooldownReadyEvent;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import org.bukkit.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Shows "is recharging" in the action bar when a click Trait is refused by the Cooldown service. */
public final class CooldownFeedback implements Listener {

    /** Cooldowns shorter than this (seconds) get no cue: it would be noise. */
    static final double MIN_CUE_SECONDS = 3;

    private final ItemRegistry items;
    private final RuneRegistry runes;

    public CooldownFeedback(ItemRegistry items, RuneRegistry runes) {
        this.items = items;
        this.runes = runes;
    }

    /** "Ready again": a short sound and "X ready" in the action bar, once when a cooldown ends. */
    @EventHandler
    public void onReady(CooldownReadyEvent event) {
        if (event.cooldownSeconds() < MIN_CUE_SECONDS) {
            return;
        }
        var player = event.player();
        player.sendActionBar(Component.translatable("rune.feedback.active_ready", "%s ready", name(event.key()))
                .color(NamedTextColor.GREEN));
        player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_CHIME, 0.6f, 1.6f);
    }

    /** A Rune id, or {@code trait:<id>} of an item; else the id with a capital. */
    Component name(String key) {
        String id = key.startsWith("trait:") ? key.substring("trait:".length()) : key;
        var rune = runes.find(id);
        if (rune.isPresent()) {
            return Component.translatable(rune.get().item().translationKey(), rune.get().item().fallbackName());
        }
        var item = items.find(id);
        if (item.isPresent()) {
            return Component.translatable(item.get().translationKey(), item.get().fallbackName());
        }
        String words = id.replace('_', ' ');
        return Component.text(words.isEmpty() ? words : Character.toUpperCase(words.charAt(0)) + words.substring(1));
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

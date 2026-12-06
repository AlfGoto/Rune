package com.alfgoto.rune.visuals.customblocks;

import com.alfgoto.rune.gameplay.customblocks.CustomCropRefusedEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Says why a Custom crop refused: Job Level too low to plant it, or no bone meal on it. */
final class CustomCropFeedback implements Listener {

    @EventHandler
    public void onRefused(CustomCropRefusedEvent event) {
        Component crop = Component.translatable("rune.custom_block." + event.crop().id());
        Component message = switch (event.reason()) {
            case LEVEL_TOO_LOW -> Component.translatable(
                    "rune.feedback.custom_crop.level",
                    "%s needs %s level %s to plant",
                    crop,
                    Component.translatable("rune.job." + event.crop().job().id()),
                    Component.text(event.crop().minLevel()));
            case NO_BOOST -> Component.translatable(
                    "rune.feedback.custom_crop.no_boost", "%s cannot be grown faster", crop);
        };
        event.player().sendActionBar(message.color(NamedTextColor.RED));
    }
}

package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.finds.VeinChangeEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Shows the Vein charges in the action bar, only to players who wear a piece with a Vein Trait. */
public final class VeinFeedback implements Listener {

    @EventHandler
    public void onVeinChange(VeinChangeEvent event) {
        if (!event.wearingVeinGear()) {
            return;
        }
        if (event.charges() == 0) {
            event.player()
                    .sendActionBar(Component.translatable("rune.feedback.vein_lost", "Vein lost")
                            .color(NamedTextColor.GRAY));
            return;
        }
        event.player()
                .sendActionBar(Component.translatable(
                                "rune.feedback.vein",
                                "Vein: %s/%s",
                                Component.text(event.charges()),
                                Component.text(event.maxCharges()))
                        .color(NamedTextColor.GOLD));
    }
}

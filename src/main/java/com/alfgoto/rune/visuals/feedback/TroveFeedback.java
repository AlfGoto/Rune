package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.finds.TroveChangeEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Shows the Trove charges in the action bar, only to players who wear a piece with a Trove Trait. */
public final class TroveFeedback implements Listener {

    @EventHandler
    public void onTroveChange(TroveChangeEvent event) {
        if (!event.wearingTroveGear()) {
            return;
        }
        if (event.charges() == 0) {
            event.player()
                    .sendActionBar(Component.translatable("rune.feedback.trove_lost", "Trove lost")
                            .color(NamedTextColor.GRAY));
            return;
        }
        event.player()
                .sendActionBar(Component.translatable(
                                "rune.feedback.trove",
                                "Trove: %s/%s",
                                Component.text(event.charges()),
                                Component.text(event.maxCharges()))
                        .color(NamedTextColor.GOLD));
    }
}

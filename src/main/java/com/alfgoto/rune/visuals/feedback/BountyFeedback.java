package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.farming.BountyChangeEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/** Shows the Bounty charges in the action bar, only to players who wear a piece with a Bounty Trait. */
public final class BountyFeedback implements Listener {

    @EventHandler
    public void onBountyChange(BountyChangeEvent event) {
        if (!event.wearingBountyGear()) {
            return;
        }
        if (event.charges() == 0) {
            event.player()
                    .sendActionBar(Component.translatable("rune.feedback.bounty_lost", "Bounty lost")
                            .color(NamedTextColor.GRAY));
            return;
        }
        event.player()
                .sendActionBar(Component.translatable(
                                "rune.feedback.bounty",
                                "Bounty: %s/%s",
                                Component.text(event.charges()),
                                Component.text(event.maxCharges()))
                        .color(NamedTextColor.GREEN));
    }
}

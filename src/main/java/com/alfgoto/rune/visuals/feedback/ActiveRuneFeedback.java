package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.runes.ActivationListener;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/**
 * Shows active effect use and cooldowns in the action bar: one line per input, the effects joined with " · "
 * (one that ran in green, one that is recharging in red).
 */
public final class ActiveRuneFeedback implements ActivationListener {

    private static final Component SEPARATOR = Component.text(" · ", NamedTextColor.GRAY);

    @Override
    public void onInput(Player player, List<Outcome> outcomes) {
        Component line = null;
        for (Outcome outcome : outcomes) {
            Component part = part(outcome);
            if (part == null) {
                continue;
            }
            line = line == null ? part : line.append(SEPARATOR).append(part);
        }
        if (line != null) {
            player.sendActionBar(line);
        }
    }

    private static Component part(Outcome outcome) {
        if (outcome.recharging()) {
            return Component.translatable(
                            "rune.feedback.active_cooldown",
                            "%s is recharging: %ss",
                            outcome.name(),
                            Component.text(XpFeedback.format(Math.ceil(outcome.seconds() * 10) / 10)))
                    .color(NamedTextColor.RED);
        }
        if (outcome.seconds() <= 0) {
            return null;
        }
        return Component.translatable(
                        "rune.feedback.active_used",
                        "%s used. Cooldown: %ss",
                        outcome.name(),
                        Component.text(XpFeedback.format(outcome.seconds())))
                .color(NamedTextColor.GREEN);
    }
}

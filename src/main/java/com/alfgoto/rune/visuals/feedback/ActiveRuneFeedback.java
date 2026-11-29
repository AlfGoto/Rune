package com.alfgoto.rune.visuals.feedback;

import com.alfgoto.rune.gameplay.runes.ActiveRuneListener;
import com.alfgoto.rune.gameplay.runes.Rune;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/** Shows Active Rune use and cooldowns in the action bar: one line per click, used and recharging Runes together. */
public final class ActiveRuneFeedback implements ActiveRuneListener {

    @Override
    public void onClick(Player player, List<Used> used, List<Recharging> recharging) {
        List<Component> parts = new ArrayList<>();
        for (Used entry : used) {
            if (entry.seconds() > 0) {
                parts.add(Component.translatable(
                                "rune.feedback.active_used",
                                "%s used. Cooldown: %ss",
                                name(entry.rune()),
                                Component.text(XpFeedback.format(entry.seconds())))
                        .color(NamedTextColor.GREEN));
            }
        }
        for (Recharging entry : recharging) {
            parts.add(Component.translatable(
                            "rune.feedback.active_cooldown",
                            "%s is recharging: %ss",
                            name(entry.rune()),
                            Component.text(XpFeedback.format(Math.ceil(entry.secondsLeft() * 10) / 10)))
                    .color(NamedTextColor.RED));
        }
        if (parts.isEmpty()) {
            return;
        }
        player.sendActionBar(
                Component.join(JoinConfiguration.separator(Component.text(" · ", NamedTextColor.DARK_GRAY)), parts));
    }

    private static Component name(Rune rune) {
        return Component.translatable(rune.item().translationKey(), rune.item().fallbackName());
    }
}

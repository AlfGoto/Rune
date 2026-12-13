package com.alfgoto.rune.gameplay.danger;

import com.alfgoto.rune.command.Subcommand;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /rune danger}: the Danger Level where you stand, with its parts. */
public final class DangerSubcommand implements Subcommand {

    private final DangerLevel danger;

    public DangerSubcommand(DangerLevel danger) {
        this.danger = danger;
    }

    @Override
    public String name() {
        return "danger";
    }

    @Override
    public void execute(CommandSender sender, List<String> args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.translatable("rune.command.player_only", "Only a player can use this.")
                    .color(NamedTextColor.RED));
            return;
        }
        DangerLevel.Breakdown b = danger.at(player.getLocation());
        sender.sendMessage(Component.translatable("rune.command.danger.total", "Danger Level: %s", number(b.total())));
        sender.sendMessage(Component.translatable("rune.command.danger.base", "- Base: %s", number(b.base())));
        sender.sendMessage(Component.translatable(
                "rune.command.danger.distance",
                "- Distance: %s blocks from spawn x %s = %s",
                number(b.distance()),
                number(b.curve()),
                number(b.distancePart())));
        sender.sendMessage(Component.translatable(
                "rune.command.danger.dimension",
                "- Dimension: %s",
                Component.translatable(
                        "rune.command.danger.dimension." + b.dimension().name().toLowerCase(Locale.ROOT))));
        if (b.night()) {
            sender.sendMessage(Component.translatable(
                    "rune.command.danger.night.yes", "- Night bonus: yes (+%s)", number(b.nightPart())));
        } else {
            sender.sendMessage(Component.translatable("rune.command.danger.night.no", "- Night bonus: no"));
        }
        if (b.underground()) {
            sender.sendMessage(
                    Component.translatable("rune.command.danger.underground", "- Underground: no night bonus here"));
        }
    }

    private static Component number(double value) {
        return Component.text(String.format(Locale.ROOT, "%.1f", value));
    }
}

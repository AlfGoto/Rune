package com.alfgoto.rune.gameplay.altar;

import com.alfgoto.rune.command.Subcommand;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** {@code /rune debug altar}: a Cursed Altar on the block you look at, night or day, at any Danger Level. */
final class DebugAltarSubcommand implements Subcommand {

    private static final int RANGE = 16;

    private final CursedAltars altars;

    DebugAltarSubcommand(CursedAltars altars) {
        this.altars = altars;
    }

    @Override
    public String name() {
        return "altar";
    }

    @Override
    public void execute(CommandSender sender, List<String> args) {
        if (!(sender instanceof Player player)) {
            return;
        }
        Block block = player.getTargetBlockExact(RANGE);
        if (block == null) {
            player.sendMessage(Component.translatable(
                            "rune.command.debug_altar.no_block", "Look at a block to place the altar.")
                    .color(NamedTextColor.RED));
            return;
        }
        altars.appear(block.getLocation().add(0.5, 1, 0.5));
        player.sendMessage(Component.translatable(
                "rune.command.debug_altar.done", "A Cursed Altar rises where you look."));
    }
}

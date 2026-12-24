package com.alfgoto.rune.gameplay.bearers;

import com.alfgoto.rune.command.Subcommand;
import com.alfgoto.rune.text.Text;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;

/** {@code /rune debug bearer <rune> [rank]}: spawns a Rune Bearer where you look. */
final class BearerDebug implements Subcommand {

    private static final int REACH = 16;

    private final RuneBearers bearers;

    BearerDebug(RuneBearers bearers) {
        this.bearers = bearers;
    }

    @Override
    public String name() {
        return "bearer";
    }

    @Override
    public void execute(CommandSender sender, List<String> args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.translatable("rune.command.player_only", "Only a player can use this.")
                    .color(NamedTextColor.RED));
            return;
        }
        BearerAbility ability = args.isEmpty()
                ? null
                : bearers.ability(args.getFirst().toLowerCase(Locale.ROOT)).orElse(null);
        int rank = rank(args);
        if (ability == null || rank < 1) {
            sender.sendMessage(Text.translatable(
                            "rune.command.bearer.usage",
                            "Usage: /rune debug bearer <%s> [rank]",
                            Component.text(String.join("|", bearers.runeIds())))
                    .color(NamedTextColor.RED));
            return;
        }
        Block block = player.getTargetBlockExact(REACH);
        Location at = block == null ? player.getLocation() : block.getLocation().add(0.5, 1, 0.5);
        Entity spawned = at.getWorld().spawnEntity(at, ability.testMob(), SpawnReason.CUSTOM);
        if (spawned instanceof Mob mob) {
            bearers.make(mob, ability, rank);
            sender.sendMessage(Text.translatable(
                    "rune.command.bearer.spawned", "Rune Bearer spawned: %s", mob.customName()));
        }
    }

    /** The Rank argument, 1 when missing, 0 when it is not a number. */
    private static int rank(List<String> args) {
        if (args.size() < 2) {
            return 1;
        }
        try {
            return Integer.parseInt(args.get(1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public List<String> complete(CommandSender sender, List<String> args) {
        if (args.size() == 1) {
            return bearers.runeIds().stream()
                    .filter(id -> id.startsWith(args.getFirst().toLowerCase(Locale.ROOT)))
                    .toList();
        }
        return args.size() == 2 ? List.of("1", "2", "3") : List.of();
    }
}

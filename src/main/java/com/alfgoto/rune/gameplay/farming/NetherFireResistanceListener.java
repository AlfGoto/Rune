package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Nether Hoe: while an unbroken tool with the {@link #NETHER_FIRE_RESISTANCE} Trait is in the main hand and the
 * player is in the Nether, they get Fire Resistance (a short effect, renewed every 10 ticks). Switching item or
 * leaving the Nether removes it at the next check. A Fire Resistance the player got from elsewhere (a potion) is
 * never replaced or removed.
 */
public final class NetherFireResistanceListener implements Listener {

    /** The effect id of the Trait binding. The binding value is 1 (on). */
    public static final String NETHER_FIRE_RESISTANCE = "nether_fire_resistance";

    private static final int PERIOD = 10;
    private static final int DURATION = 30;

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Predicate<ItemStack> isBroken;
    /** Players whose current Fire Resistance is ours. */
    private final Set<UUID> given = new HashSet<>();

    public NetherFireResistanceListener(
            Plugin plugin, ItemRegistry items, ToolLoadout loadout, Predicate<ItemStack> isBroken) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
        this.isBroken = isBroken;
    }

    /** Starts the repeating check. */
    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, PERIOD, PERIOD);
    }

    void tick() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            check(player);
        }
    }

    void check(Player player) {
        PotionEffect current = player.getPotionEffect(PotionEffectType.FIRE_RESISTANCE);
        if (active(player)) {
            if (current == null || given.contains(player.getUniqueId())) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, DURATION, 0, true, false));
                given.add(player.getUniqueId());
            }
        } else if (given.remove(player.getUniqueId())) {
            player.removePotionEffect(PotionEffectType.FIRE_RESISTANCE);
        }
    }

    boolean active(Player player) {
        if (player.getWorld().getEnvironment() != World.Environment.NETHER) {
            return false;
        }
        ItemStack tool = player.getInventory().getItemInMainHand();
        return tool != null
                && items.of(tool).isPresent()
                && !isBroken.test(tool)
                && loadout.total(tool, NETHER_FIRE_RESISTANCE) > 0;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        given.remove(event.getPlayer().getUniqueId());
    }
}

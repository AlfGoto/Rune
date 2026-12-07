package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

/**
 * Mushroom Hoe: while an unbroken tool with the {@link #TRAIT} Trait is in the main hand and the player is
 * underground, the player has Night Vision. Underground means no sky light at the player's block (no other Trait
 * defines it). The effect is renewed every 10 ticks, so it never flickers, and removed when it stops applying.
 */
public final class UndergroundNightVisionListener implements Listener {

    /** The effect id of the Trait binding. The binding value is 1 (on). */
    public static final String TRAIT = "underground_night_vision";

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final Predicate<ItemStack> isBroken;
    /** Length of each Night Vision (config). Must be above the 10 tick renewal and the 10 s blink mark. */
    private final int ticks;
    private final Set<UUID> withNightVision = new HashSet<>();

    public UndergroundNightVisionListener(
            Plugin plugin, ItemRegistry items, ToolLoadout loadout, Predicate<ItemStack> isBroken, int ticks) {
        this.plugin = plugin;
        this.items = items;
        this.loadout = loadout;
        this.isBroken = isBroken;
        this.ticks = ticks;
    }

    /** Starts the repeating check (every 10 ticks). */
    public void start() {
        plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
    }

    private void tick() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            apply(player, active(player));
        }
    }

    boolean active(Player player) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        return !tool.getType().isAir()
                && items.of(tool).isPresent()
                && !isBroken.test(tool)
                && Stacking.total(TRAIT, loadout.sources(tool, player)) > 0
                && isUnderground(player);
    }

    /** No sky light at the player's block. */
    static boolean isUnderground(Player player) {
        return player.getLocation().getBlock().getLightFromSky() == 0;
    }

    void apply(Player player, boolean on) {
        UUID id = player.getUniqueId();
        PotionEffect current = player.getPotionEffect(PotionEffectType.NIGHT_VISION);
        if (on) {
            // Never replace a longer Night Vision (potion).
            if (current == null || current.getDuration() <= ticks) {
                player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, ticks, 0, true, false, true));
                withNightVision.add(id);
            }
        } else if (withNightVision.remove(id) && current != null && current.getDuration() <= ticks) {
            player.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        withNightVision.remove(event.getPlayer().getUniqueId());
    }
}

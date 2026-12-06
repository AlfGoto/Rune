package com.alfgoto.rune.gameplay.farming;

import com.alfgoto.rune.foundations.blocktracking.FarmingCrops;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

/**
 * Adds a Bounty charge for each new crop type harvested and drops it when its time runs out. A Harvest is a
 * Farming {@link JobActionEvent} on a block, so only natural Harvests count (no young crop, no bone-meal
 * growth, no placed block) and a Sweep or Harvest Wave that takes two types gives two charges. Every change
 * fires a {@link BountyChangeEvent}. Charges are counted for everyone; the Traits only read them on worn Bounty gear.
 */
final class BountyListener implements Listener {

    private final Plugin plugin;
    private final Bounty bounty;
    private final ToolLoadout loadout;
    private final long resetTicks;
    /** The charges last told to the player, so an expiry or a refresh that changes nothing stays silent. */
    private final Map<UUID, Integer> shown = new HashMap<>();

    BountyListener(Plugin plugin, Bounty bounty, ToolLoadout loadout, int resetSeconds) {
        this.plugin = plugin;
        this.bounty = bounty;
        this.loadout = loadout;
        this.resetTicks = resetSeconds * 20L;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJobAction(JobActionEvent event) {
        Block block = event.block();
        if (block == null || !"farming".equals(event.job().id())) {
            return;
        }
        // Only crops and berry plants count: spread mushrooms and sea pickles give XP but no charge.
        Material type = block.getType();
        if (!FarmingCrops.isCrop(type) && !FarmingCrops.BERRY_PLANTS.contains(type)) {
            return;
        }
        Player player = event.player();
        UUID id = player.getUniqueId();
        bounty.harvest(id, cropType(type));
        announce(player);
        // Check again once this type's charge has run out (one tick after, so it is really out).
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                announce(player);
            }
        }, resetTicks + 1);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        bounty.reset(id);
        shown.remove(id);
    }

    /** Kelp is one crop type whatever the block (tip or stem). */
    static Material cropType(Material material) {
        return material == Material.KELP_PLANT ? Material.KELP : material;
    }

    private void announce(Player player) {
        UUID id = player.getUniqueId();
        int charges = bounty.charges(id);
        if (shown.getOrDefault(id, 0) == charges) {
            return;
        }
        if (charges == 0) {
            shown.remove(id);
        } else {
            shown.put(id, charges);
        }
        boolean worn = loadout.wornSources(player).stream()
                .map(Stacking.Source::effectId)
                .anyMatch(BountyRules::isBountyEffect);
        plugin.getServer()
                .getPluginManager()
                .callEvent(new BountyChangeEvent(player, charges, bounty.maxCharges(), worn));
    }
}

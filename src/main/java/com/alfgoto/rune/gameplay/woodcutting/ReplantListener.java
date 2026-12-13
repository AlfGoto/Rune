package com.alfgoto.rune.gameplay.woodcutting;

import com.alfgoto.rune.foundations.triggers.TreeFelled;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.planting.Replanter;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import java.util.List;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Replant: when the player fells a tree with a Rune Tool that has the Rune (or the Trait), a sapling of the
 * same wood type is planted where the tree stood. It uses one sapling (propagule, fungus) from the player's
 * inventory per log of the base; with none, nothing is planted. It is skipped where the sapling could not
 * stand (no soil, something in the way). Creative players pay nothing. The sapling is planted one tick later
 * because the last log is still in the world while {@link TreeFelled} runs. Planting does not fire a block
 * place event, so it is not a player-placed block.
 */
final class ReplantListener implements Listener {

    private final Plugin plugin;
    private final ItemRegistry items;
    private final ActiveEffects active;

    ReplantListener(Plugin plugin, ItemRegistry items, ActiveEffects active) {
        this.plugin = plugin;
        this.items = items;
        this.active = active;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onTreeFelled(TreeFelled event) {
        ItemStack tool = event.item();
        if (items.of(tool).isEmpty() || Stacking.total(ReplantRules.REPLANT, active.tool(event.player())) < 1) {
            return;
        }
        Player player = event.player();
        List<Block> bases = event.bases();
        if (bases.isEmpty()) {
            return;
        }
        // The wood type comes from the last log: it is the only log still in the world (the bases may be air).
        Optional<Material> found = ReplantRules.saplingFor(event.lastLog().getType());
        if (found.isEmpty()) {
            return;
        }
        Material sapling = found.get();
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            for (Block base : bases) {
                Replanter.plant(player, base, sapling.createBlockData(), sapling);
            }
        });
    }
}

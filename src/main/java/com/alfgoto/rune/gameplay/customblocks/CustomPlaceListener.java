package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.plugin.Plugin;

/**
 * Placing a solid Custom Block's item (a note block underneath) puts the Custom Block. Block Tracking tags it
 * {@code placed} like any placed block, so breaking it again gives no Job XP.
 */
final class CustomPlaceListener implements Listener {

    private final Plugin plugin;
    private final CustomBlocks blocks;
    private final CustomBlockRules rules;
    private final ItemRegistry items;

    CustomPlaceListener(Plugin plugin, CustomBlocks blocks, CustomBlockRules rules, ItemRegistry items) {
        this.plugin = plugin;
        this.blocks = blocks;
        this.rules = rules;
        this.items = items;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Optional<CustomBlock> custom = items.of(event.getItemInHand())
                .map(RuneItem::id)
                .flatMap(rules::solidOfItem)
                .flatMap(solid -> blocks.find(solid.id()))
                .filter(CustomBlock::isSolid);
        if (custom.isEmpty()) {
            return;
        }
        Block block = event.getBlockPlaced();
        BlockData data = CustomBlocks.data(custom.get());
        block.setBlockData(data, false);
        // Vanilla finishes the placement after the event (neighbour updates): set it again on the next tick.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (block.getType() == Material.NOTE_BLOCK) {
                block.setBlockData(data, false);
            }
        });
    }
}

package com.alfgoto.rune.gameplay.drops;

import com.alfgoto.rune.foundations.triggers.BlockOrigin;
import com.alfgoto.rune.foundations.triggers.Triggers;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.inventory.ItemStack;

/** What a {@link DropPipeline.Step} gets: the drop event and where the block came from (read once). */
public record DropContext(BlockDropItemEvent event, BlockOrigin origin) {

    public static DropContext of(BlockDropItemEvent event, Triggers triggers) {
        return new DropContext(event, triggers.originOf(event.getBlock()));
    }

    public Player player() {
        return event.getPlayer();
    }

    /** The item in the player's main hand. */
    public ItemStack tool() {
        return event.getPlayer().getInventory().getItemInMainHand();
    }
}

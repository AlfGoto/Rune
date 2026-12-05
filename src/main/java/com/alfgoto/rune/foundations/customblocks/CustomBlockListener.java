package com.alfgoto.rune.foundations.customblocks;

import java.util.List;
import org.bukkit.Material;
import org.bukkit.Note;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.NoteBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPhysicsEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.NotePlayEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Keeps Custom Blocks what they are (ADR 0006).
 *
 * <ul>
 *   <li>A note block on a reserved note never changes: no tuning, no sound, no redstone or neighbour update, and
 *       explosions do not break it (like ancient debris).
 *   <li>A vanilla note block is tuned 0 to 19 and back to 0, so a player can never make a reserved note.
 *   <li>A crop tag is dropped when its block is broken or something is planted over it.
 * </ul>
 */
public final class CustomBlockListener implements Listener {

    private final CustomBlocks blocks;

    public CustomBlockListener(CustomBlocks blocks) {
        this.blocks = blocks;
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || block.getType() != Material.NOTE_BLOCK
                || !(block.getBlockData() instanceof NoteBlock noteBlock)) {
            return;
        }
        if (ReservedNotes.isReserved(noteBlock)) {
            // A Custom Block is not a note block: no tuning, and the held item is used as on any other block
            // (a block in hand is placed against it). ALLOW is needed: with the block use denied, Paper only
            // uses the item when told so.
            event.setUseInteractedBlock(Event.Result.DENY);
            event.setUseItemInHand(Event.Result.ALLOW);
            return;
        }
        if (noteBlock.getNote().getId() != ReservedNotes.LAST_VANILLA || !tunes(event.getPlayer())) {
            return;
        }
        // Vanilla would tune 19 to 20, a reserved note: wrap to 0 instead.
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        noteBlock.setNote(new Note(0));
        block.setBlockData(noteBlock);
    }

    /** Vanilla tunes on a right-click, except while sneaking with something in a hand. */
    private static boolean tunes(Player player) {
        boolean emptyHands = player.getInventory().getItemInMainHand().getType().isAir()
                && player.getInventory().getItemInOffHand().getType().isAir();
        return !player.isSneaking() || emptyHands;
    }

    /** No sound from a Custom Block (left-click or redstone). */
    @EventHandler(priority = EventPriority.LOW)
    public void onNotePlay(NotePlayEvent event) {
        if (ReservedNotes.isReserved(event.getBlock().getBlockData())) {
            event.setCancelled(true);
        }
    }

    /** No redstone or neighbour update on a Custom Block (they would change its powered flag or instrument). */
    @EventHandler(priority = EventPriority.LOW)
    public void onPhysics(BlockPhysicsEvent event) {
        Block block = event.getBlock();
        if (block.getType() == Material.NOTE_BLOCK && ReservedNotes.isReserved(block.getBlockData())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onEntityExplode(EntityExplodeEvent event) {
        keepSolids(event.blockList());
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onBlockExplode(BlockExplodeEvent event) {
        keepSolids(event.blockList());
    }

    private static void keepSolids(List<Block> blocks) {
        blocks.removeIf(block -> block.getType() == Material.NOTE_BLOCK
                && ReservedNotes.isReserved(block.getBlockData()));
    }

    /**
     * Runs after Triggers (this module depends on it): the Rune break event reads the crop tag first, then it
     * goes.
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (blocks.isCropType(event.getBlock().getType())) { // skip the chunk read for every other block
            blocks.clear(event.getBlock());
        }
    }

    /** Planting a vanilla seed where a Custom crop was (it was trampled, washed away...) makes a vanilla crop. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (blocks.isCropType(event.getBlockPlaced().getType())) {
            blocks.clear(event.getBlockPlaced());
        }
    }
}

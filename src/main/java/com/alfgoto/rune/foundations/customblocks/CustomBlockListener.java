package com.alfgoto.rune.foundations.customblocks;

import java.util.List;
import org.bukkit.Axis;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Note;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.Orientable;
import org.bukkit.block.data.type.NoteBlock;
import org.bukkit.entity.LivingEntity;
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
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;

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

    /**
     * Runs after protection plugins. No {@code ignoreCancelled}: our LOW handler sets the block use to DENY, which
     * already counts as cancelled. A plugin that cancels the click sets the item use to DENY too, so nothing is
     * placed. The {@link BlockPlaceEvent} lets protections refuse the placement as well.
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onInteractPlace(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || block == null || block.getType() != Material.NOTE_BLOCK
                || !ReservedNotes.isReserved(block.getBlockData())
                || event.useItemInHand() == Event.Result.DENY) {
            return;
        }
        placeAgainst(event, block);
    }

    /**
     * The client thinks it clicked an interactable note block, so it never predicts a placement and the vanilla
     * item use did not place anything in game. A full solid block in hand is therefore placed by the server
     * (with a {@link BlockPlaceEvent}). Other items keep the vanilla path.
     */
    private static void placeAgainst(PlayerInteractEvent event, Block clicked) {
        ItemStack stack = event.getItem();
        EquipmentSlot hand = event.getHand();
        BlockFace face = event.getBlockFace();
        if (stack == null || hand == null || !stack.getType().isBlock() || !stack.getType().isOccluding()) {
            return;
        }
        Player player = event.getPlayer();
        BlockData data = stack.getType().createBlockData();
        if (data instanceof Orientable orientable) {
            orientable.setAxis(switch (face) {
                case EAST, WEST -> Axis.X;
                case NORTH, SOUTH -> Axis.Z;
                default -> Axis.Y;
            });
        } else if (data instanceof Directional directional) {
            BlockFace facing = player.getFacing().getOppositeFace();
            if (directional.getFaces().contains(facing)) {
                directional.setFacing(facing);
            }
        }
        event.setUseItemInHand(Event.Result.DENY); // placed here: the vanilla item use must not run too
        Block target = clicked.getRelative(face);
        if (!target.isReplaceable() || target.getY() < target.getWorld().getMinHeight()
                || target.getY() >= target.getWorld().getMaxHeight()
                || !target.getWorld().getNearbyEntities(BoundingBox.of(target), e -> e instanceof LivingEntity)
                        .isEmpty()) {
            return;
        }
        BlockState replaced = target.getState();
        target.setBlockData(data, true);
        BlockPlaceEvent place = new BlockPlaceEvent(target, replaced, clicked, stack, player, true, hand);
        Bukkit.getPluginManager().callEvent(place);
        if (place.isCancelled() || !place.canBuild()) {
            replaced.update(true, false);
            return;
        }
        if (player.getGameMode() != GameMode.CREATIVE) {
            stack.setAmount(stack.getAmount() - 1);
            player.getInventory().setItem(hand, stack.getAmount() > 0 ? stack : null);
        }
        player.swingHand(hand);
        // The client predicted (sneaking) or refused (not sneaking) the placement: send the real state.
        player.sendBlockChange(target.getLocation(), data);
        player.updateInventory();
        Sound sound = data.getSoundGroup().getPlaceSound();
        target.getWorld().playSound(target.getLocation().add(0.5, 0.5, 0.5), sound, 1f, 0.8f);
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

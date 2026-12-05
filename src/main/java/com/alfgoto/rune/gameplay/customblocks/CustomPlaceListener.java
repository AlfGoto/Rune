package com.alfgoto.rune.gameplay.customblocks;

import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.ReservedNotes;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;

/**
 * Places a solid Custom Block from its item (ADR 0006). The item is not a block item (paper underneath), so the
 * client never shows a note block while it waits: the server puts the Custom Block and the client sees it as it
 * is. A {@link BlockPlaceEvent} is fired, so protection plugins can refuse it and Block Tracking tags it
 * {@code placed} (no Job XP when mined again).
 */
final class CustomPlaceListener implements Listener {

    private final CustomBlocks blocks;
    private final CustomBlockRules rules;
    private final ItemRegistry items;

    CustomPlaceListener(CustomBlocks blocks, CustomBlockRules rules, ItemRegistry items) {
        this.blocks = blocks;
        this.rules = rules;
        this.items = items;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlace(PlayerInteractEvent event) {
        Block clicked = event.getClickedBlock();
        ItemStack stack = event.getItem();
        EquipmentSlot hand = event.getHand();
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || clicked == null || stack == null || hand == null) {
            return;
        }
        Optional<CustomBlock> custom = items.of(stack)
                .map(RuneItem::id)
                .flatMap(rules::solidOfItem)
                .flatMap(solid -> blocks.find(solid.id()))
                .filter(CustomBlock::isSolid);
        if (custom.isEmpty()) {
            return;
        }
        Player player = event.getPlayer();
        // A chest, a door...: open it, like with any item. Sneaking places against it, like vanilla.
        boolean customClicked = ReservedNotes.isReserved(clicked.getBlockData());
        if (clicked.getType().isInteractable() && !customClicked && !player.isSneaking()) {
            return;
        }
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        BlockFace face = event.getBlockFace();
        Block target = clicked.isReplaceable() ? clicked : clicked.getRelative(face);
        if (!canPlaceAt(target)) {
            return;
        }
        BlockState replaced = target.getState();
        target.setBlockData(CustomBlocks.data(custom.get()), false);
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
        target.getWorld().playSound(target.getLocation().add(0.5, 0.5, 0.5), Sound.BLOCK_DEEPSLATE_PLACE, 1f, 0.8f);
    }

    /** Air, water, grass...: and no living entity standing in the block. */
    private static boolean canPlaceAt(Block target) {
        if (!target.isReplaceable() || target.getY() < target.getWorld().getMinHeight()
                || target.getY() >= target.getWorld().getMaxHeight()) {
            return false;
        }
        BoundingBox cube = BoundingBox.of(target);
        for (Entity entity : target.getWorld().getNearbyEntities(cube)) {
            if (entity instanceof LivingEntity) {
                return false;
            }
        }
        return true;
    }
}

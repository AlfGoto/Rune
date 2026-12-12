package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.triggers.BreakCause;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The Tunnel Rune (docs/jobs/excavation.md): digging a block with a shovel that has it also digs the blocks around,
 * in the plane of the dug face: 1×2, 2×2 or 3×3 per Rank (see {@link TunnelShape}). Only shovel blocks are taken
 * (never bedrock). Sneaking digs one block. The extra blocks go through {@link BlockBreaker}: full Job XP, Mastery,
 * tool wear, and Finds at the area multiplier (×0.25).
 */
final class TunnelListener implements Listener {

    static final String EFFECT_ID = "tunnel";

    private final ItemRegistry items;
    private final ToolLoadout loadout;
    private final BlockBreaker multiBreak;
    private final Predicate<ItemStack> isBroken;
    /** The face each player last started to dig: the break event does not tell it. */
    private final Map<UUID, BlockFace> faces = new HashMap<>();

    TunnelListener(ItemRegistry items, ToolLoadout loadout, BlockBreaker multiBreak, Predicate<ItemStack> isBroken) {
        this.items = items;
        this.loadout = loadout;
        this.multiBreak = multiBreak;
        this.isBroken = isBroken;
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() == Action.LEFT_CLICK_BLOCK && event.useInteractedBlock() != Event.Result.DENY) {
            faces.put(event.getPlayer().getUniqueId(), event.getBlockFace());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        faces.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onBlockBreak(RuneBlockBreakEvent event) {
        // Always forget the seen face, even when this break starts no tunnel (no stale face left behind).
        BlockFace face = faces.remove(event.player().getUniqueId());
        // Only the player's own break of a shovel block starts a tunnel: blocks broken by an effect never start another.
        if (event.cause() != BreakCause.TOOL
                || BlockBreaker.isSingleBlock(event.player())
                || items.of(event.item()).isEmpty()
                || !isDiggable(event.block())) {
            return;
        }
        int rank = (int) Math.round(Stacking.total(EFFECT_ID, loadout.sources(event.item(), event.player())));
        if (rank < 1) {
            return;
        }
        if (face == null || !face.isCartesian()) {
            face = lookFace(event.player());
        }
        multiBreak.breakAll(
                event.player(),
                blocks(event.block(), face, event.player().getFacing(), rank),
                tool -> items.of(tool).isPresent() && !isBroken.test(tool));
    }

    /**
     * The extra blocks of the tunnel. {@code face} is the side that was dug (the tunnel goes the other way);
     * {@code facing} is the player's horizontal direction, used as "up" on the plane when digging up or down.
     */
    static List<Block> blocks(Block dug, BlockFace face, BlockFace facing, int rank) {
        int dy = -face.getModY();
        int[] up;
        int[] right;
        if (dy == 0) {
            up = new int[] {0, 1, 0};
            right = new int[] {face.getModZ(), 0, -face.getModX()};
        } else {
            int fx = facing.getModX();
            int fz = facing.getModZ();
            if (fx == 0 && fz == 0) {
                fz = 1;
            }
            up = new int[] {fx, 0, fz};
            right = new int[] {-fz, 0, fx};
        }
        List<Block> found = new ArrayList<>();
        for (int[] cell : TunnelShape.cells(rank)) {
            Block block = dug.getRelative(
                    right[0] * cell[0] + up[0] * cell[1],
                    right[1] * cell[0] + up[1] * cell[1],
                    right[2] * cell[0] + up[2] * cell[1]);
            if (isDiggable(block)) {
                found.add(block);
            }
        }
        return found;
    }

    /** A block a shovel digs: no air, fluids or unbreakable blocks (bedrock...). */
    private static boolean isDiggable(Block block) {
        return Tag.MINEABLE_SHOVEL.isTagged(block.getType()) && block.getType().getHardness() >= 0;
    }

    /** The side the player faces, when the click was not seen: the strongest axis of where they look. */
    private static BlockFace lookFace(Player player) {
        var look = player.getEyeLocation().getDirection();
        double x = Math.abs(look.getX());
        double y = Math.abs(look.getY());
        double z = Math.abs(look.getZ());
        if (y >= x && y >= z) {
            return look.getY() > 0 ? BlockFace.DOWN : BlockFace.UP;
        }
        if (x >= z) {
            return look.getX() > 0 ? BlockFace.WEST : BlockFace.EAST;
        }
        return look.getZ() > 0 ? BlockFace.NORTH : BlockFace.SOUTH;
    }
}

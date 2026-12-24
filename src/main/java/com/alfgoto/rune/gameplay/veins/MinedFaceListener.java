package com.alfgoto.rune.gameplay.veins;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;
import org.jspecify.annotations.Nullable;

/**
 * Base of a listener that needs the side of the block a player mines (docs/services/mined-face.md): the break event
 * does not tell it, so it is remembered from the click that started the break.
 */
public abstract class MinedFaceListener implements Listener {

    private final Map<UUID, BlockFace> faces = new HashMap<>();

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

    /** The face the player last started to mine, then forgets it. Null when no click was seen: use {@link #lookFace}. */
    protected final @Nullable BlockFace takeFace(Player player) {
        return faces.remove(player.getUniqueId());
    }

    /** The side the player faces, when the click was not seen: the strongest axis of where they look. */
    protected static BlockFace lookFace(Player player) {
        Vector look = player.getEyeLocation().getDirection();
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

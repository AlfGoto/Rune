package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.playerrunes.WallHolds;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityToggleGlideEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

/**
 * Wall Climb (docs/jobs/agility/wall-climb.md): a wall is a ladder. The player who touches a wall gets vines with no
 * face in the cells along it, sent to them only. The pack draws nothing for such a vine, and their own game does
 * the climbing: ladder speed, slow slide, sneak to stay, no fall damage. The server pushes nothing.
 */
final class WallClimb implements Listener {

    static final String ID = "wall_climb";

    /** How far from the player a wall still counts as touched, in blocks. */
    static final double REACH = 0.15;
    /** How much the look must point at the wall to climb it (1 = straight at it). */
    private static final double TOWARD = 0.35;
    /** A player falling faster than this per tick has not caught the wall yet, so their fall still counts. */
    private static final double CAUGHT_FALL = 0.35;
    /** Ticks of fall covered by vines below a falling player, so their game finds the ladder in time. */
    private static final int FALL_LEAD_TICKS = 4;
    private static final int MAX_BELOW = 6;
    /** The vines are sent again this often: the player's game can lose one (hitting it, a shape update). */
    static final int REFRESH_TICKS = 10;
    /** Ticks after the last climb during which the flying kick is cancelled. */
    private static final int KICK_GRACE_TICKS = 40;
    /** Letting go for less than this is the same climb: no new grab sound. */
    private static final int REGRAB_TICKS = 10;
    private static final int STEP_SOUND_TICKS = 8;

    private static final List<BlockFace> SIDES =
            List.of(BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST);

    /** Cells a vine can stand in for: nothing there to bump into or to see disappear (but plants underfoot). */
    private static final Set<Material> FREE = Set.of(
            Material.AIR, Material.CAVE_AIR, Material.VOID_AIR, Material.SHORT_GRASS, Material.TALL_GRASS,
            Material.FERN, Material.LARGE_FERN, Material.DEAD_BUSH);

    /** What only the player's own game knows. */
    interface Senses {

        boolean forward(Player player);

        boolean inWater(Player player);

        /** Whether there is something solid right against that side of the player. */
        boolean touches(Player player, BlockFace side);

        static Senses of() {
            return new Senses() {
                @Override
                public boolean forward(Player player) {
                    return player.getCurrentInput().isForward();
                }

                @Override
                public boolean inWater(Player player) {
                    return player.isInWater();
                }

                @Override
                public boolean touches(Player player, BlockFace side) {
                    BoundingBox body = player.getBoundingBox();
                    // Without the lowest and highest bits, so floor and ceiling are not walls.
                    BoundingBox probe = new BoundingBox(body.getMinX(), body.getMinY() + 0.01, body.getMinZ(),
                            body.getMaxX(), body.getMaxY() - 0.01, body.getMaxZ())
                            .shift(side.getModX() * REACH, 0, side.getModZ() * REACH);
                    return player.getWorld().hasCollisionsIn(probe);
                }
            };
        }
    }

    private static final class Hold {
        final Map<Block, PrivateDisplays.Handle> vines = new HashMap<>();
        double lastY;
        int ticks;
    }

    private final Predicate<Player> rune;
    private final PrivateDisplays displays;
    private final WallHolds walls;
    private final Senses senses;
    private final BlockData vine;
    private final Map<UUID, Hold> holds = new HashMap<>();
    /** The last tick of each player's last climb. */
    private final Map<UUID, Integer> lastHeld = new HashMap<>();

    /**
     * @param rune whether a player wears the Rune
     * @param vine what is shown: a vine with no face
     */
    WallClimb(Predicate<Player> rune, PrivateDisplays displays, WallHolds walls, Senses senses, BlockData vine) {
        this.rune = rune;
        this.displays = displays;
        this.walls = walls;
        this.senses = senses;
        this.vine = vine;
    }

    /** One tick: grabs, follows or lets go of the wall. */
    void tick(Player player) {
        Hold hold = holds.get(player.getUniqueId());
        if (!mayClimb(player)) {
            release(player);
            return;
        }
        Set<BlockFace> sides = EnumSet.noneOf(BlockFace.class);
        for (BlockFace side : SIDES) {
            if (senses.touches(player, side)) {
                sides.add(side);
            }
        }
        Block feet = player.getLocation().getBlock();
        boolean pushing = senses.forward(player) && facing(player, sides);
        if (hold == null) {
            if (!pushing || !startable(player, feet, sides)) {
                return;
            }
        } else if (player.isOnGround() && !pushing) {
            // Walking along a wall must not feel like standing in a vine.
            release(player);
            return;
        }

        double y = player.getLocation().getY();
        double fall = hold == null ? 0 : Math.max(0, hold.lastY - y);
        Set<Block> cells = cells(player, feet, sides, fall);
        if (cells.isEmpty()) {
            release(player);
            return;
        }
        boolean grabbed = hold == null;
        if (grabbed) {
            hold = new Hold();
            holds.put(player.getUniqueId(), hold);
            walls.start(player);
        }
        show(player, hold, cells);

        boolean climbing = !grabbed && y > hold.lastY + 0.05;
        if (fall <= CAUGHT_FALL) {
            player.setFallDistance(0);
        }
        hold.lastY = y;
        hold.ticks++;
        sound(player, sides, grabbed, climbing && hold.ticks % STEP_SOUND_TICKS == 0);
        lastHeld.put(player.getUniqueId(), player.getTicksLived());
    }

    private void sound(Player player, Set<BlockFace> sides, boolean grabbed, boolean step) {
        Integer last = lastHeld.get(player.getUniqueId());
        boolean newClimb = grabbed && (last == null || player.getTicksLived() - last > REGRAB_TICKS);
        if (!newClimb && !step) {
            return;
        }
        Block feet = player.getLocation().getBlock();
        List<Block> wall = sides.stream().map(feet::getRelative).filter(WallClimb::isWall).limit(1).toList();
        EffectUsedEvent.fire(player, ID, player.getLocation(), wall, newClimb ? 1 : 0);
    }

    private boolean mayClimb(Player player) {
        return rune.test(player)
                && !player.isDead()
                && player.getGameMode() != GameMode.SPECTATOR
                && !player.isFlying()
                && !player.isGliding()
                && !player.isSleeping()
                && !player.isInsideVehicle()
                && !senses.inWater(player);
    }

    private static boolean facing(Player player, Set<BlockFace> sides) {
        Vector look = Direction.FORWARD.heading(player.getLocation().getYaw());
        return sides.stream()
                .anyMatch(side -> side.getModX() * look.getX() + side.getModZ() * look.getZ() > TOWARD);
    }

    /**
     * A climb starts only on a wall at least 2 blocks high: the block beside the feet and the one above it, or the
     * one below it when there is no floor there.
     */
    private static boolean startable(Player player, Block feet, Set<BlockFace> sides) {
        Vector look = Direction.FORWARD.heading(player.getLocation().getYaw());
        boolean overFloor = isFree(feet.getRelative(BlockFace.DOWN));
        for (BlockFace side : sides) {
            if (side.getModX() * look.getX() + side.getModZ() * look.getZ() <= TOWARD) {
                continue;
            }
            Block wall = feet.getRelative(side);
            if (isWall(wall)
                    && (isWall(wall.getRelative(BlockFace.UP))
                            || (overFloor && isWall(wall.getRelative(BlockFace.DOWN))))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Where the vines go: the feet, one below (more when falling) so the slide is smooth, and one above once the
     * eyes are higher than it. The eyes are never inside a vine: its outline would catch every click.
     */
    private static Set<Block> cells(Player player, Block feet, Set<BlockFace> sides, double fall) {
        int below = 1 + Math.min(MAX_BELOW, (int) Math.ceil(fall * FALL_LEAD_TICKS));
        double eyes = player.getLocation().getY() + player.getEyeHeight();
        int above = (int) Math.floor(eyes) > feet.getY() + 1 ? 1 : 0;
        Set<Block> cells = new HashSet<>();
        for (int up = -below; up <= above; up++) {
            Block cell = feet.getRelative(0, up, 0);
            if (isFree(cell) && sides.stream().anyMatch(side -> isWall(cell.getRelative(side)))) {
                cells.add(cell);
            }
        }
        return cells;
    }

    private static boolean isFree(Block block) {
        return FREE.contains(block.getType());
    }

    private static boolean isWall(Block block) {
        return block.getType().isSolid();
    }

    private void show(Player player, Hold hold, Set<Block> cells) {
        boolean refresh = hold.ticks % REFRESH_TICKS == REFRESH_TICKS - 1;
        for (Block shown : new ArrayList<>(hold.vines.keySet())) {
            if (refresh || !cells.contains(shown) || hold.vines.get(shown).isRemoved()) {
                hold.vines.remove(shown).remove();
            }
        }
        for (Block cell : cells) {
            hold.vines.computeIfAbsent(cell, c -> displays.fakeBlock(player, c.getLocation(), vine));
        }
    }

    /** Lets go: the real blocks are sent back. */
    void release(Player player) {
        Hold hold = holds.remove(player.getUniqueId());
        if (hold != null) {
            hold.vines.values().forEach(PrivateDisplays.Handle::remove);
            walls.end(player);
        }
    }

    /** No wings on a ladder: Space climbs. */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onGlide(EntityToggleGlideEvent event) {
        if (event.isGliding() && event.getEntity() instanceof Player player && holds.containsKey(player.getUniqueId())
                && !player.isOnGround()) {
            event.setCancelled(true);
        }
    }

    /** The server sees no ladder, so no reason to hang there: no kick for a climber. */
    @EventHandler(ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        Integer last = lastHeld.get(event.getPlayer().getUniqueId());
        if (event.getCause() == PlayerKickEvent.Cause.FLYING_PLAYER && last != null
                && event.getPlayer().getTicksLived() - last <= KICK_GRACE_TICKS) {
            event.setCancelled(true);
        }
    }

    /** Before the move, while the player is still in this world: the real blocks go back where they belong. */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        release(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        release(event.getEntity());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        release(event.getPlayer());
        lastHeld.remove(event.getPlayer().getUniqueId());
    }
}

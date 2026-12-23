package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.playerrunes.WallHolds;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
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

    /** The numbers, config "runes.wall_climb" (docs/jobs/agility/wall-climb.md). */
    record Numbers(
            double reach,
            double toward,
            double caughtFall,
            int fallLeadTicks,
            int maxBelow,
            int refreshTicks,
            int kickGraceTicks,
            int regrabTicks,
            int stepSoundTicks) {

        /** Their config keys, in the order of the record. */
        static final String[] KEYS = {
            "reach", "toward", "caught-fall", "fall-lead-ticks", "max-below", "refresh-ticks", "kick-grace-ticks",
            "regrab-ticks", "step-sound-ticks"
        };

        /** @param number the value of a config key */
        static Numbers read(ToDoubleFunction<String> number) {
            double[] n = Arrays.stream(KEYS).mapToDouble(number).toArray();
            // The two cycles are never under 1 tick.
            return new Numbers(n[0], n[1], n[2], (int) n[3], (int) n[4], Math.max(1, (int) n[5]), (int) n[6],
                    (int) n[7], Math.max(1, (int) n[8]));
        }
    }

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

        /** @param reach how far from the player a wall still counts as touched, in blocks */
        static Senses of(double reach) {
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
                            .shift(side.getModX() * reach, 0, side.getModZ() * reach);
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
    private final Numbers numbers;
    private final Map<UUID, Hold> holds = new HashMap<>();
    /** The last tick of each player's last climb. */
    private final Map<UUID, Integer> lastHeld = new HashMap<>();

    /**
     * @param rune whether a player wears the Rune
     * @param vine what is shown: a vine with no face
     */
    WallClimb(
            Predicate<Player> rune,
            PrivateDisplays displays,
            WallHolds walls,
            Senses senses,
            BlockData vine,
            Numbers numbers) {
        this.numbers = numbers;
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
        if (fall <= numbers.caughtFall()) {
            player.setFallDistance(0);
        }
        hold.lastY = y;
        hold.ticks++;
        sound(player, sides, grabbed, climbing && hold.ticks % numbers.stepSoundTicks() == 0);
        lastHeld.put(player.getUniqueId(), player.getTicksLived());
    }

    private void sound(Player player, Set<BlockFace> sides, boolean grabbed, boolean step) {
        Integer last = lastHeld.get(player.getUniqueId());
        boolean newClimb = grabbed && (last == null || player.getTicksLived() - last > numbers.regrabTicks());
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

    private boolean facing(Player player, Set<BlockFace> sides) {
        Vector look = Direction.FORWARD.heading(player.getLocation().getYaw());
        return sides.stream()
                .anyMatch(side -> side.getModX() * look.getX() + side.getModZ() * look.getZ() > numbers.toward());
    }

    /**
     * A climb starts only on a wall at least 2 blocks high: the block beside the feet and the one above it, or the
     * one below it when there is no floor there.
     */
    private boolean startable(Player player, Block feet, Set<BlockFace> sides) {
        Vector look = Direction.FORWARD.heading(player.getLocation().getYaw());
        boolean overFloor = isFree(feet.getRelative(BlockFace.DOWN));
        for (BlockFace side : sides) {
            if (side.getModX() * look.getX() + side.getModZ() * look.getZ() <= numbers.toward()) {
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
    private Set<Block> cells(Player player, Block feet, Set<BlockFace> sides, double fall) {
        int below = 1 + Math.min(numbers.maxBelow(), (int) Math.ceil(fall * numbers.fallLeadTicks()));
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
        boolean refresh = hold.ticks % numbers.refreshTicks() == numbers.refreshTicks() - 1;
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
                && event.getPlayer().getTicksLived() - last <= numbers.kickGraceTicks()) {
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

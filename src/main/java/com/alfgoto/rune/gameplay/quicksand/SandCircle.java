package com.alfgoto.rune.gameplay.quicksand;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Player;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * The quicksand of a circle: thin tiles of sand laid on the ground, in a spiral that turns like a whirlpool. Only
 * shown ({@link PrivateDisplays}, to the players near at the click): no block changes.
 */
final class SandCircle implements Swallows.SandShow {

    private static final double VIEW_RANGE = 48;
    private static final int ARMS = 3;
    /** How much the arms bend, per block from the centre. */
    private static final double BEND = 0.3;
    /** Turns of one arm per tick. */
    private static final double SPEED = 0.05;

    private final PrivateDisplays displays;

    SandCircle(PrivateDisplays displays) {
        this.displays = displays;
    }

    private record Tile(PrivateDisplays.Shown<BlockDisplay> shown, int x, int z) {}

    @Override
    public Shown show(Location center, int radius) {
        World world = center.getWorld();
        int floor = (int) Math.floor(center.getY() - 0.5);
        List<Player> viewers = world.getPlayers().stream()
                .filter(p -> p.getLocation().distanceSquared(center) <= VIEW_RANGE * VIEW_RANGE)
                .toList();
        List<Tile> tiles = new ArrayList<>();
        for (Shapes.Offset offset : Shapes.disc(radius, Shapes.NO_CAP)) {
            Block ground = ground(world, center.getBlockX() + offset.x(), floor, center.getBlockZ() + offset.z());
            if (ground == null) {
                continue;
            }
            Location at = new Location(
                    world, ground.getX(), ground.getBoundingBox().getMaxY() + 0.01, ground.getZ());
            for (Player viewer : viewers) {
                var shown = displays.showBlock(viewer, at, sand(offset.x(), offset.z(), 0).createBlockData(),
                        display -> display.setTransformation(new Transformation(
                                new Vector3f(), new AxisAngle4f(), new Vector3f(1, 0.02f, 1), new AxisAngle4f())));
                tiles.add(new Tile(shown, offset.x(), offset.z()));
            }
        }
        return new Shown() {
            @Override
            public void turn(int age) {
                if (age % 4 != 0) {
                    return;
                }
                for (Tile tile : tiles) {
                    Material now = sand(tile.x(), tile.z(), age);
                    if (!tile.shown().isRemoved() && tile.shown().entity().getBlock().getMaterial() != now) {
                        tile.shown().entity().setBlock(now.createBlockData());
                    }
                }
            }

            @Override
            public void remove() {
                tiles.forEach(tile -> tile.shown().remove());
            }
        };
    }

    /** The top block of the ground of one column, one block up or two down from {@code floor}; or null. */
    private static Block ground(World world, int x, int floor, int z) {
        for (int y = floor + 1; y >= floor - 2; y--) {
            Block block = world.getBlockAt(x, y, z);
            if (block.getType().isSolid() && !block.getRelative(0, 1, 0).getType().isSolid()) {
                return block;
            }
        }
        return null;
    }

    /** Which sand the tile at {@code (x, z)} from the centre shows at {@code age}: the spiral. */
    static Material sand(int x, int z, int age) {
        double turn = Math.atan2(z, x) / (2 * Math.PI) * ARMS + Math.hypot(x, z) * BEND - age * SPEED;
        return turn - Math.floor(turn) < 0.5 ? Material.SAND : Material.SMOOTH_SANDSTONE;
    }
}

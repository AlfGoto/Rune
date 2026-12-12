package com.alfgoto.rune.gameplay.blast;

import com.alfgoto.rune.foundations.area.Shapes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/** The blocks a blast breaks around the mined block: a 3x3 square (Blast Mine) or a 3x3x3 cube (Great Blast). */
public final class BlastArea {

    /** The axis of the face being mined: the 3x3 square of Blast Mine is flat against it. */
    public enum Axis {
        X,
        Y,
        Z
    }

    /** How far (blocks) the player's look is traced to find the face they mine. */
    private static final double FACE_REACH = 8;

    private BlastArea() {}

    /** The 8 blocks around {@code origin} in the plane flat to {@code axis}, nearest first, that {@code accept}. */
    public static List<Block> square(Block origin, Axis axis, Predicate<Block> accept) {
        return around(origin, axis, accept);
    }

    /** The 26 blocks around {@code origin}, nearest first, that {@code accept}. */
    public static List<Block> cube(Block origin, Predicate<Block> accept) {
        return around(origin, null, accept);
    }

    private static List<Block> around(Block origin, Axis flatAxis, Predicate<Block> accept) {
        List<Block> blocks = new ArrayList<>();
        List<Shapes.Offset> offsets = new ArrayList<>(Shapes.cube(1, Shapes.NO_CAP));
        // Nearest first (face blocks, then edges, then corners): a break loop that stops early keeps the closest.
        offsets.sort(Comparator.comparingInt(Shapes.Offset::distanceSquared));
        for (Shapes.Offset offset : offsets) {
            boolean outOfPlane = (flatAxis == Axis.X && offset.x() != 0)
                    || (flatAxis == Axis.Y && offset.y() != 0)
                    || (flatAxis == Axis.Z && offset.z() != 0);
            if (outOfPlane || offset.distanceSquared() == 0) {
                continue;
            }
            Block block = offset.of(origin);
            if (accept.test(block)) {
                blocks.add(block);
            }
        }
        return blocks;
    }

    /**
     * The axis of the face the player is mining on {@code block}: the face their look hits, or when that is not
     * this block, the axis they look along the most.
     */
    public static Axis faceAxis(Player player, Block block) {
        Location eye = player.getEyeLocation();
        RayTraceResult hit =
                player.getWorld().rayTraceBlocks(eye, eye.getDirection(), FACE_REACH, FluidCollisionMode.NEVER, true);
        if (hit != null && block.equals(hit.getHitBlock()) && hit.getHitBlockFace() != null) {
            return axisOf(new Vector(
                    hit.getHitBlockFace().getModX(),
                    hit.getHitBlockFace().getModY(),
                    hit.getHitBlockFace().getModZ()));
        }
        return axisOf(eye.getDirection());
    }

    /** The axis a direction points along the most. */
    public static Axis axisOf(Vector direction) {
        double x = Math.abs(direction.getX());
        double y = Math.abs(direction.getY());
        double z = Math.abs(direction.getZ());
        if (y >= x && y >= z) {
            return Axis.Y;
        }
        return x >= z ? Axis.X : Axis.Z;
    }
}

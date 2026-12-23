package com.alfgoto.rune.gameplay.prototype;

import com.alfgoto.rune.command.Subcommand;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.displays.PrivateDisplays;
import com.alfgoto.rune.foundations.displays.PrivateDisplaysModule;
import com.alfgoto.rune.foundations.input.Direction;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Input;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.MultipleFacing;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

/**
 * THROWAWAY prototype for issue #953 ("Can Wall Climb feel smooth?"). Never merged.
 *
 * <p>{@code /rune debug wallclimb <push|push2|gravity|vine|vineslow|off> [seconds]}. No Rune, no lang, no config.
 */
@AutoService(RuneModule.class)
public final class WallClimbPrototypeModule implements RuneModule, Listener, Subcommand {

    private enum Variant {
        /** Upward velocity every tick. */
        PUSH,
        /** Upward velocity every 2 ticks. */
        PUSH2,
        /** Gravity about 0 and one push, pushed again only if the player stops rising. */
        GRAVITY,
        /** A fake vine for this player only, sped up to the same speed as the others. */
        VINE,
        /** A fake vine for this player only, at the vanilla ladder speed. */
        VINESLOW
    }

    /** About 4 blocks per second. */
    private static final double SPEED = 0.2;
    /** Every 2 ticks, gravity eats a part of the push: this one averages {@link #SPEED}. */
    private static final double SPEED_EVERY_2 = 0.2416;
    /**
     * The game does {@code y = (y - gravity) * 0.98} each tick. With this small negative gravity, {@link #SPEED}
     * stays exactly {@link #SPEED}: no slow down, so nothing to correct.
     */
    private static final double CLIMB_GRAVITY = -(SPEED / 0.98 - SPEED);
    /** The gravity layer that turns the default 0.08 into {@link #CLIMB_GRAVITY}. */
    private static final double GRAVITY_LAYER = CLIMB_GRAVITY / 0.08 - 1;

    private static final String LAYER = "wallclimb_prototype";
    /** Speed into the wall, so the player stays against it. */
    private static final double INTO_WALL = 0.1;
    private static final double SIDEWAYS = 0.1;
    private static final double REACH = 0.15;
    private static final int STALL_TICKS = 6;

    private static final class Climber {
        Variant variant;
        int maxTicks;
        int usedTicks;
        boolean climbing;
        int ticks;
        double highest;
        int stalled;
        int corrections;
        int lastClimbAge;
        final Map<Block, PrivateDisplays.Handle> vines = new HashMap<>();
    }

    private final Map<UUID, Climber> climbers = new HashMap<>();
    private AttributeLayers layers;
    private PrivateDisplays displays;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(HeartbeatModule.class, PrivateDisplaysModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        layers = new AttributeLayers(ctx.plugin());
        displays = ctx.get(PrivateDisplays.class);
        ctx.listen(this);
        ctx.debug(this);
        ctx.get(Heartbeat.class).every(1, (player, effects) -> tick(player));
    }

    @Override
    public String name() {
        return "wallclimb";
    }

    @Override
    public void execute(CommandSender sender, List<String> args) {
        if (!(sender instanceof Player player)) {
            return;
        }
        String word = args.isEmpty() ? "" : args.getFirst().toLowerCase(Locale.ROOT);
        Variant variant = null;
        for (Variant v : Variant.values()) {
            if (v.name().toLowerCase(Locale.ROOT).equals(word)) {
                variant = v;
            }
        }
        if (variant == null && !word.equals("off")) {
            player.sendMessage(Component.text(
                    "Usage: /rune debug wallclimb <push|push2|gravity|vine|vineslow|off> [seconds]"));
            return;
        }
        double seconds = 1;
        if (args.size() > 1) {
            try {
                seconds = Math.clamp(Double.parseDouble(args.get(1)), 0.1, 30);
            } catch (NumberFormatException e) {
                player.sendMessage(Component.text("Not a number: " + args.get(1)));
                return;
            }
        }
        forget(player);
        if (variant == null) {
            player.sendMessage(Component.text("Wall Climb prototype: off"));
            return;
        }
        Climber climber = new Climber();
        climber.variant = variant;
        climber.maxTicks = (int) Math.round(seconds * 20);
        climbers.put(player.getUniqueId(), climber);
        player.sendMessage(Component.text("Wall Climb prototype: " + word + ", " + seconds + " s"));
    }

    @Override
    public List<String> complete(CommandSender sender, List<String> args) {
        if (args.size() != 1) {
            return List.of();
        }
        return List.of("push", "push2", "gravity", "vine", "vineslow", "off").stream()
                .filter(word -> word.startsWith(args.getFirst().toLowerCase(Locale.ROOT)))
                .toList();
    }

    private void tick(Player player) {
        Climber c = climbers.get(player.getUniqueId());
        if (c == null) {
            return;
        }
        boolean landed = player.isOnGround() || standsOnSolid(player);
        if (landed) {
            c.usedTicks = 0;
        }
        BlockFace wall = landed || !mayClimb(player) ? null : wall(player);
        if (wall == null || c.usedTicks >= c.maxTicks) {
            stop(player, c);
            return;
        }
        boolean starting = !c.climbing;
        if (starting) {
            c.climbing = true;
            c.ticks = 0;
            c.stalled = 0;
            c.corrections = 0;
            c.highest = player.getY();
        }
        switch (c.variant) {
            case PUSH -> push(player, wall, SPEED);
            case PUSH2 -> {
                if (c.ticks % 2 == 0) {
                    push(player, wall, SPEED_EVERY_2);
                }
            }
            case GRAVITY -> gravity(player, c, wall, starting);
            case VINE, VINESLOW -> vines(player, c, wall);
        }
        c.ticks++;
        c.usedTicks++;
        c.lastClimbAge = player.getTicksLived();
        player.setFallDistance(0);
        String fixes = c.variant == Variant.GRAVITY ? " · fixes " + c.corrections : "";
        player.sendActionBar(Component.text(String.format(Locale.ROOT, "%s · %.1f s left · ping %d ms%s",
                c.variant.name().toLowerCase(Locale.ROOT), (c.maxTicks - c.usedTicks) / 20.0, player.getPing(),
                fixes)));
    }

    /** A block right under the feet. A bit narrower than the player, so a touched wall is never "ground". */
    private static boolean standsOnSolid(Player player) {
        BoundingBox body = player.getBoundingBox();
        return player.getWorld().hasCollisionsIn(new BoundingBox(body.getMinX() + 0.01, body.getMinY() - 0.1,
                body.getMinZ() + 0.01, body.getMaxX() - 0.01, body.getMinY(), body.getMaxZ() - 0.01));
    }

    private static boolean mayClimb(Player player) {
        return player.getGameMode() != GameMode.SPECTATOR
                && !player.isFlying()
                && !player.isGliding()
                && !player.isInsideVehicle()
                && !player.isInWater()
                && player.getCurrentInput().isForward();
    }

    /** The side of the wall the player is looking at and touching, or null. */
    private static BlockFace wall(Player player) {
        Vector look = Direction.FORWARD.heading(player.getLocation().getYaw());
        BoundingBox body = player.getBoundingBox().expand(0, -0.01, 0);
        BlockFace x = look.getX() > 0 ? BlockFace.EAST : BlockFace.WEST;
        BlockFace z = look.getZ() > 0 ? BlockFace.SOUTH : BlockFace.NORTH;
        boolean xFirst = Math.abs(look.getX()) >= Math.abs(look.getZ());
        for (BlockFace face : xFirst ? new BlockFace[] {x, z} : new BlockFace[] {z, x}) {
            double toward = face.getModX() * look.getX() + face.getModZ() * look.getZ();
            BoundingBox probe = body.clone().shift(face.getModX() * REACH, 0, face.getModZ() * REACH);
            if (toward > 0.35 && player.getWorld().hasCollisionsIn(probe)) {
                return face;
            }
        }
        return null;
    }

    /** A velocity up and into the wall. The strafe keys still move along the wall. */
    private static void push(Player player, BlockFace wall, double up) {
        Input input = player.getCurrentInput();
        float yaw = player.getLocation().getYaw();
        Vector side = new Vector();
        if (input.isLeft()) {
            side.add(Direction.LEFT.heading(yaw));
        }
        if (input.isRight()) {
            side.add(Direction.RIGHT.heading(yaw));
        }
        double x = wall.getModX() != 0 ? wall.getModX() * INTO_WALL : side.getX() * SIDEWAYS;
        double z = wall.getModZ() != 0 ? wall.getModZ() * INTO_WALL : side.getZ() * SIDEWAYS;
        player.setVelocity(new Vector(x, up, z));
    }

    private void gravity(Player player, Climber c, BlockFace wall, boolean starting) {
        if (starting) {
            layers.set(player, Attribute.GRAVITY, LAYER, GRAVITY_LAYER, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
            push(player, wall, SPEED);
            return;
        }
        if (player.getY() > c.highest + 0.01) {
            c.highest = player.getY();
            c.stalled = 0;
        } else if (++c.stalled >= STALL_TICKS) {
            c.stalled = 0;
            c.corrections++;
            push(player, wall, SPEED);
        }
    }

    /** Fake vines from just under the feet to a bit above the head, sent before the player gets there. */
    private void vines(Player player, Climber c, BlockFace wall) {
        if (c.variant == Variant.VINE) {
            layers.set(player, Attribute.GRAVITY, LAYER, GRAVITY_LAYER, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
        }
        Block feet = player.getLocation().getBlock();
        for (int up = -1; up <= 3; up++) {
            Block cell = feet.getRelative(0, up, 0);
            if (c.vines.containsKey(cell) || !cell.getType().isAir() || !cell.getRelative(wall).getType().isSolid()) {
                continue;
            }
            MultipleFacing vine = (MultipleFacing) Material.VINE.createBlockData();
            vine.setFace(wall, true);
            c.vines.put(cell, displays.fakeBlock(player, cell.getLocation(), vine));
        }
    }

    private void stop(Player player, Climber c) {
        c.climbing = false;
        layers.clear(player, Attribute.GRAVITY, LAYER);
        c.vines.values().forEach(PrivateDisplays.Handle::remove);
        c.vines.clear();
    }

    private void forget(Player player) {
        Climber c = climbers.remove(player.getUniqueId());
        if (c != null) {
            stop(player, c);
        }
    }

    @Override
    public void disable() {
        climbers.forEach((id, c) -> {
            Player player = Bukkit.getPlayer(id);
            if (player != null) {
                stop(player, c);
            }
        });
        climbers.clear();
    }

    /** The server sees no vine and no reason to float: never kick a climber for flying. */
    @EventHandler(ignoreCancelled = true)
    public void onKick(PlayerKickEvent event) {
        Climber c = climbers.get(event.getPlayer().getUniqueId());
        if (c != null && event.getCause() == PlayerKickEvent.Cause.FLYING_PLAYER
                && event.getPlayer().getTicksLived() - c.lastClimbAge <= 40) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        forget(event.getPlayer());
    }
}

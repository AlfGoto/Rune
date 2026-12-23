package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.random.RandomGenerator;
import net.kyori.adventure.util.TriState;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Item;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * Bobbers in lava ({@code docs/jobs/fishing/lava-fishing.md}). Vanilla only floats and bites in water, so:
 *
 * <ul>
 *   <li>Without the effect, a bobber that reaches lava burns up.
 *   <li>With it, the bobber <b>rides an empty item display</b> just above the surface. A passenger does not move by
 *       itself, on the server and the client alike: no jitter.
 *   <li>It must stay out of the lava block. The player's game sets a bobber that touches lava on fire by itself, and
 *       the server cannot hide those flames ({@code setVisualFire} only rules the server's own fire). A riding bobber
 *       still drops {@value #RIDING_DROP} blocks each tick before it is put back on its float.
 *   <li>The bite is timed here, with the hook's own wait and lure times, and the usual {@link PlayerFishEvent}s are
 *       fired, so the spot rule, loot, XP and Quests work as in water.
 *   <li>The game counts nothing down in lava, so {@link BiteSpeed} has nothing to read: its speed is applied to the
 *       countdowns here. The catch window is not touched.
 * </ul>
 *
 * <p>Only the rod in the main hand counts. A player has one bobber at most. {@link #beat} runs every tick.
 */
final class LavaBobbers implements Listener {

    /** The wake is drawn every this many ticks. */
    private static final int WAKE_TICKS = 2;

    /** How far vanilla gravity moves a riding bobber down in a tick, in blocks. */
    static final double RIDING_DROP = 0.03;

    /** Where the lava surface is drawn, in blocks above the bottom of its block. */
    private static final double SURFACE = 0.9;

    /** How far a sunk bobber is lifted to find the surface. */
    private static final int MAX_CLIMB = 32;

    /** How far the wake starts per tick of swimming left, in blocks. */
    private static final double WAKE_SPEED = 0.1;

    private enum Phase {
        WAITING,
        LURING,
        BITING
    }

    private static final class Line {
        final Player player;
        final FishHook hook;
        final EquipmentSlot hand;
        final int slot;
        /** Null until the bobber floats on lava. */
        ItemDisplay support;

        /** The surface lava block under the float. */
        Block lava;

        /** The lava surface under the float: where the particles are. */
        Location surface;

        /** Where the float rests, out of the lava. */
        Location rest;

        Phase phase = Phase.WAITING;
        int ticks;

        /** Part of a tick not taken off the wait or the swim yet (a speed like 1.5). */
        double owed;

        /** Ticks spent floating: paces the wake. */
        int age;

        double wakeAngle;

        Line(Player player, FishHook hook, EquipmentSlot hand, int slot) {
            this.player = player;
            this.hook = hook;
            this.hand = hand;
            this.slot = slot;
        }
    }

    /** A catch still on its way to its player. */
    private record Flight(UUID player, Item item) {}

    private final LavaSettings settings;
    private final Predicate<Player> canFishInLava;
    private final BiConsumer<Long, Runnable> later;
    private final BiConsumer<Player, EquipmentSlot> wear;
    private final ToDoubleFunction<Location> biteSpeed;
    private final RandomGenerator random;
    private final Map<UUID, Line> lines = new HashMap<>();
    private final Set<Flight> flights = new HashSet<>();

    /**
     * {@code later} runs a task after a number of ticks; {@code wear} damages the rod in a hand by 1; {@code biteSpeed}
     * is how fast fish come to a bobber there ({@code 1} = normal).
     */
    LavaBobbers(
            LavaSettings settings,
            Predicate<Player> canFishInLava,
            BiConsumer<Long, Runnable> later,
            BiConsumer<Player, EquipmentSlot> wear,
            ToDoubleFunction<Location> biteSpeed,
            RandomGenerator random) {
        this.settings = settings;
        this.canFishInLava = canFishInLava;
        this.later = later;
        this.wear = wear;
        this.biteSpeed = biteSpeed;
        this.random = random;
    }

    // MONITOR: nobody cancels the cast or the reel after this.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        switch (event.getState()) {
            case FISHING -> {
                forget(player);
                EquipmentSlot hand = event.getHand() == null ? EquipmentSlot.HAND : event.getHand();
                lines.put(
                        player.getUniqueId(),
                        new Line(player, event.getHook(), hand, player.getInventory().getHeldItemSlot()));
            }
            case REEL_IN, IN_GROUND -> reel(event);
            default -> {
                // Bites and catches need nothing here.
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        cut(event.getPlayer());
        loseCatches(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        cut(event.getEntity());
        loseCatches(event.getEntity());
    }

    /** One tick of this player's bobber. */
    void beat(Player player) {
        Line line = lines.get(player.getUniqueId());
        if (line == null) {
            return;
        }
        // Vanilla already dropped the bobber (no rod left in hand, too far).
        if (!line.hook.isValid()) {
            forget(player);
        } else if (player.isDead() || !player.getWorld().equals(line.hook.getWorld())) {
            cut(player);
        } else if (line.support == null) {
            // A bobber stuck on a mob (a strider) follows it: neither floated nor burnt.
            if (line.hook.getHookedEntity() == null && isLava(line.hook.getLocation().getBlock())) {
                if (mayFloat(line)) {
                    afloat(line);
                } else {
                    burn(line);
                }
            }
        } else if (player.getInventory().getHeldItemSlot() != line.slot) {
            cut(player);
        } else if (!mayFloat(line)) {
            burn(line);
        } else if (line.hook.getHookedEntity() != null
                || !line.support.isValid()
                || !isLava(line.lava)) {
            sink(line);
        } else {
            swim(line);
        }
    }

    /** Removes every bobber that floats (the plugin stops). */
    void clear() {
        List.copyOf(lines.values()).forEach(line -> {
            if (line.support != null) {
                cut(line.player);
            }
        });
        lines.clear();
    }

    private boolean mayFloat(Line line) {
        return line.hand == EquipmentSlot.HAND && canFishInLava.test(line.player);
    }

    private void afloat(Line line) {
        Block block = line.hook.getLocation().getBlock();
        for (int i = 0; i < MAX_CLIMB && isLava(block.getRelative(BlockFace.UP)); i++) {
            block = block.getRelative(BlockFace.UP);
        }
        Location at = line.hook.getLocation();
        line.lava = block;
        line.surface = new Location(at.getWorld(), at.getX(), block.getY() + SURFACE, at.getZ());
        line.rest = new Location(at.getWorld(), at.getX(), block.getY() + settings.floatHeight(), at.getZ());
        line.support = at.getWorld().spawn(line.rest,ItemDisplay.class, display -> display.setPersistent(false));
        line.hook.setVelocity(new Vector());
        line.hook.setFireTicks(0);
        line.hook.setVisualFire(TriState.FALSE);
        line.support.addPassenger(line.hook);
        waitForFish(line);
    }

    /** The bobber no longer floats: back to vanilla physics. */
    private void sink(Line line) {
        line.support.remove();
        line.support = null;
    }

    private void burn(Line line) {
        EffectUsedEvent.fire(line.player, "lava_bobber_burn", line.hook.getLocation(), List.of(), 0);
        cut(line.player);
    }

    /** Removes the bobber itself. */
    private void cut(Player player) {
        Line line = lines.get(player.getUniqueId());
        if (line != null) {
            forget(player);
            line.hook.remove();
        }
    }

    /** Stops following the bobber and removes what holds it. */
    private void forget(Player player) {
        Line line = lines.remove(player.getUniqueId());
        if (line != null && line.support != null) {
            line.support.remove();
        }
    }

    /** Removes the catches that have not arrived: vanilla gives nothing to a player who left or died. */
    private void loseCatches(Player player) {
        flights.removeIf(flight -> {
            boolean theirs = flight.player().equals(player.getUniqueId());
            if (theirs) {
                flight.item().remove();
            }
            return theirs;
        });
    }

    private void waitForFish(Line line) {
        line.phase = Phase.WAITING;
        line.ticks = between(line.hook.getMinWaitTime(), line.hook.getMaxWaitTime());
    }

    private void swim(Line line) {
        line.age++;
        line.ticks -= line.phase == Phase.BITING ? 1 : fasterTick(line);
        switch (line.phase) {
            case WAITING -> {
                if (line.ticks > 0) {
                    return;
                }
                // Cancelled outside a Fishing Spot.
                if (fire(line, PlayerFishEvent.State.LURED)) {
                    line.phase = Phase.LURING;
                    line.ticks = between(line.hook.getMinLureTime(), line.hook.getMaxLureTime());
                    line.wakeAngle = random.nextDouble() * 2 * Math.PI;
                } else {
                    waitForFish(line);
                }
            }
            case LURING -> {
                if (line.ticks <= 0) {
                    bite(line);
                } else if (line.age % WAKE_TICKS == 0) {
                    double distance = line.ticks * WAKE_SPEED;
                    Location wake = line.surface
                            .clone()
                            .add(Math.cos(line.wakeAngle) * distance, 0, Math.sin(line.wakeAngle) * distance);
                    EffectUsedEvent.fire(line.player, "lava_bobber_wake", wake, List.of(), 0);
                }
            }
            case BITING -> {
                if (line.ticks <= 0) {
                    fire(line, PlayerFishEvent.State.FAILED_ATTEMPT);
                    moveTo(line, line.rest);
                    waitForFish(line);
                }
            }
        }
    }

    /** How many ticks of the wait or the swim pass in this one. */
    private int fasterTick(Line line) {
        line.owed += biteSpeed.applyAsDouble(line.rest);
        int whole = (int) line.owed;
        line.owed -= whole;
        return whole;
    }

    private void bite(Line line) {
        if (!fire(line, PlayerFishEvent.State.BITE)) {
            waitForFish(line);
            return;
        }
        line.phase = Phase.BITING;
        line.ticks = between(settings.biteMinTicks(), settings.biteMaxTicks());
        EffectUsedEvent.fire(line.player, "lava_bobber_bite", line.surface, List.of(), 0);
        moveTo(line, line.rest.clone().subtract(0, settings.biteDip(), 0));
    }

    private static void moveTo(Line line, Location to) {
        // Paper keeps the passengers on a teleport.
        line.support.teleport(to);
    }

    /** False when a listener cancelled it. */
    private static boolean fire(Line line, PlayerFishEvent.State state) {
        return new PlayerFishEvent(line.player, null, line.hook, line.hand, state).callEvent();
    }

    /** The player reels in: vanilla sees no bite, so a catch is given here. */
    private void reel(PlayerFishEvent event) {
        Line line = lines.get(event.getPlayer().getUniqueId());
        if (line == null || !line.hook.equals(event.getHook())) {
            return;
        }
        if (line.support != null && line.phase == Phase.BITING) {
            land(line, event.getState() == PlayerFishEvent.State.REEL_IN);
        }
        forget(line.player);
    }

    /**
     * The catch flies to the player and cannot burn. {@code wearRod}: damage the rod by 1, as vanilla does for a
     * catch (a bobber on the ground already costs the rod more).
     */
    private void land(Line line, boolean wearRod) {
        Player player = line.player;
        Location from = line.rest.clone();
        // The stack is a stand-in: the loot listener swaps it, like the vanilla catch.
        Item item = from.getWorld().dropItem(from, new ItemStack(Material.COD), dropped -> {
            dropped.setInvulnerable(true);
            dropped.setVisualFire(TriState.FALSE);
            dropped.setPickupDelay(0);
        });
        PlayerFishEvent caught =
                new PlayerFishEvent(player, item, line.hook, line.hand, PlayerFishEvent.State.CAUGHT_FISH);
        caught.setExpToDrop(between(settings.catchXpMin(), settings.catchXpMax()));
        if (!caught.callEvent()) {
            item.remove();
            return;
        }
        item.setVelocity(CatchArc.velocity(from, player.getLocation()));
        follow(player, item);
        int experience = caught.getExpToDrop();
        if (experience > 0) {
            player.getWorld()
                    .spawn(
                            player.getLocation().add(0, 0.5, 0),
                            ExperienceOrb.class,
                            orb -> orb.setExperience(experience));
        }
        if (wearRod) {
            wear.accept(player, line.hand);
        }
    }

    /** An extra catch of a lava bobber flies like the first one: it cannot burn and cannot get lost. */
    @EventHandler
    public void onExtraCatch(FishingCatchEvent event) {
        FishingCatchEvent.Extra extra = event.extra();
        Line line = lines.get(event.getPlayer().getUniqueId());
        if (extra == null || line == null || line.support == null || !line.hook.equals(extra.reel().getHook())) {
            return;
        }
        extra.item().setInvulnerable(true);
        extra.item().setVisualFire(TriState.FALSE);
        follow(event.getPlayer(), extra.item());
    }

    /** It may hit a ledge and fall back into the lava: bring it to the player. */
    private void follow(Player player, Item item) {
        Flight flight = new Flight(player.getUniqueId(), item);
        flights.add(flight);
        later.accept((long) settings.itemRescueTicks(), () -> {
            if (flights.remove(flight) && item.isValid()) {
                item.teleport(player.getLocation());
            }
        });
    }

    private int between(int min, int max) {
        return min + random.nextInt(Math.max(0, max - min) + 1);
    }

    private static boolean isLava(Block block) {
        return block.getType() == Material.LAVA;
    }
}

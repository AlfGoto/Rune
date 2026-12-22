package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.places.PlaceRegistry;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.function.Function;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * The Fishing Spots of the server ({@code docs/jobs/fishing.md}). Spots are shared, exist only near players and never
 * load a chunk. Everything runs from {@link #beat}, called for each online player on the same tick.
 */
public final class FishingSpots {

    /** How far {@link #create} climbs to find the surface above the targeted block. */
    private static final int MAX_CLIMB = 16;

    private static final int TICKS_PER_SECOND = 20;

    private static final List<Material> LIQUIDS =
            Arrays.stream(SpotFamily.values()).map(SpotFamily::liquid).distinct().toList();

    /** The centre itself first, then its neighbours: a random column often hits the edge of a small pool. */
    private static final int[][] CENTRES = {
        {0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
    };

    /** A spot that disappeared, and when. */
    private record Ended(FishingSpot spot, long at) {}

    private final SpotRules rules;
    private final SpotSettings settings;
    private final Function<World, SpotWorld> worlds;
    private final Supplier<? extends Collection<? extends Player>> players;
    private final LongSupplier clock;
    private final Random random;

    private final List<FishingSpot> spots = new ArrayList<>();
    private final List<Ended> ended = new ArrayList<>();
    private final List<ToDoubleFunction<Player>> frequencyBonuses = new ArrayList<>();
    private final List<ToDoubleFunction<Player>> durationBonuses = new ArrayList<>();

    FishingSpots(
            PlaceRegistry places,
            SpotSettings settings,
            Function<World, SpotWorld> worlds,
            Supplier<? extends Collection<? extends Player>> players,
            LongSupplier clock,
            Random random) {
        this.rules = new SpotRules(places);
        this.settings = settings;
        this.worlds = worlds;
        this.players = players;
        this.clock = clock;
        this.random = random;
    }

    /** The living spot this location is in (a bobber), if any. */
    public Optional<FishingSpot> at(Location location) {
        long now = clock.getAsLong();
        return spots.stream()
                .filter(spot -> spot.endsAt() > now && spot.contains(location))
                .findFirst();
    }

    /**
     * Creates a spot where a player targets (the block they look at), for Chum. Same rules as any spot (size, depth,
     * biome, no overlap), except that it may come back where one just was. Empty when it cannot be there.
     */
    public Optional<FishingSpot> create(Player by, Location target) {
        World world = target.getWorld();
        SpotWorld view = worlds.apply(world);
        int x = target.getBlockX();
        int y = target.getBlockY();
        int z = target.getBlockZ();
        if (!view.isLoaded(x, z)) {
            return Optional.empty();
        }
        // The targeted block may be under the surface, or just above it (the shore of a pool).
        if (!isLiquid(view, x, y, z) && isLiquid(view, x, y - 1, z)) {
            y--;
        }
        for (int i = 0; i < MAX_CLIMB && isLiquid(view, x, y + 1, z); i++) {
            y++;
        }
        long now = clock.getAsLong();
        Optional<FishingSpot> spot = place(view, world, x, y, z, now, false, by);
        spot.ifPresent(created -> announce(by, created));
        return spot;
    }

    /** Adds a bonus to how often spots appear around a player ({@code 0.2} = +20%). */
    public void addFrequencyBonus(ToDoubleFunction<Player> bonus) {
        frequencyBonuses.add(bonus);
    }

    /** Adds a bonus to how long spots around a player stay ({@code 0.2} = +20%). */
    public void addDurationBonus(ToDoubleFunction<Player> bonus) {
        durationBonuses.add(bonus);
    }

    /** 1 plus every frequency bonus: the time from one new spot to the next is divided by it. */
    public double frequencyFactor(Player player) {
        return factor(frequencyBonuses, player);
    }

    /** 1 plus every duration bonus: the lifetime of a new spot is multiplied by it. */
    public double durationFactor(Player player) {
        return factor(durationBonuses, player);
    }

    /** The living spots, in the order they appeared. */
    List<FishingSpot> living() {
        return List.copyOf(spots);
    }

    /** One beat for one player: ends old spots, adds one near them if needed, draws the ones near them. */
    void beat(Player player) {
        long now = clock.getAsLong();
        Location at = player.getLocation();
        for (FishingSpot spot : spots) {
            if (isNear(spot, at)) {
                spot.seenAt = now;
            }
        }
        expire(now);
        for (FishingSpot spot : List.copyOf(spots)) {
            if (isNear(spot, at) && spot.drawnAt != now) {
                draw(player, spot, now);
            }
        }
        double frequency = best(at, player, this::frequencyFactor);
        long holding = spots.stream()
                .filter(spot -> isNear(spot, at) && holdsItsPlace(spot, frequency, now))
                .count();
        if (holding < settings.perArea() && !isWaiting(player, frequency, now)) {
            spawnNear(player, now);
        }
    }

    /**
     * Whether a living spot still stops the next one from appearing. Without a bonus it does until it disappears.
     * With one, the next is due after (lifetime + gap) / factor, so there are that many times more spots.
     */
    private boolean holdsItsPlace(FishingSpot spot, double frequency, long now) {
        double cycle = spot.endsAt() - spot.bornAt() + (double) settings.gapSeconds() * TICKS_PER_SECOND;
        return (now - spot.bornAt()) * frequency < cycle;
    }

    private void draw(Player player, FishingSpot spot, long now) {
        SpotWorld view = worlds.apply(spot.world());
        if (!rules.isLoaded(view, spot.x(), spot.z())) {
            return;
        }
        // The water may be gone (drained, filled, frozen over).
        if (rules.familyAt(view, spot.x(), spot.y(), spot.z()).isEmpty()) {
            end(spot, now);
            return;
        }
        spot.drawnAt = now;
        EffectUsedEvent.fire(
                player, "fishing_spot_" + spot.family().id(), spot.center(), List.of(), SpotRules.SIZE / 2.0);
    }

    private void expire(long now) {
        long unseen = (long) settings.unseenSeconds() * TICKS_PER_SECOND;
        for (FishingSpot spot : List.copyOf(spots)) {
            if (spot.endsAt() <= now || now - spot.seenAt > unseen) {
                end(spot, now);
            }
        }
        long memory = (long) Math.max(settings.restSeconds(), settings.gapSeconds()) * TICKS_PER_SECOND;
        ended.removeIf(old -> now - old.at() >= memory);
    }

    private void end(FishingSpot spot, long now) {
        spots.remove(spot);
        ended.add(new Ended(spot, now));
    }

    /** True for a short while after a spot near the player disappeared. */
    private boolean isWaiting(Player player, double frequency, long now) {
        double gap = settings.gapSeconds() * TICKS_PER_SECOND / frequency;
        Location at = player.getLocation();
        return ended.stream().anyMatch(old -> now - old.at() < gap && isNear(old.spot(), at));
    }

    /** Tries a few random columns around the player. A player with no water around costs little. */
    private void spawnNear(Player player, long now) {
        Location at = player.getLocation();
        World world = at.getWorld();
        SpotWorld view = worlds.apply(world);
        int min = settings.minDistance();
        int range = settings.maxDistance() - min;
        for (int i = 0; i < settings.tries(); i++) {
            double angle = random.nextDouble() * 2 * Math.PI;
            double distance = min + random.nextDouble() * range;
            int x = (int) Math.floor(at.getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(at.getZ() + Math.sin(angle) * distance);
            if (!view.isLoaded(x, z)) {
                continue;
            }
            for (int y = at.getBlockY() + settings.searchUp(); y >= at.getBlockY() - settings.searchDown(); y--) {
                if (isLiquid(view, x, y, z) && view.isOpen(x, y + 1, z)) {
                    Optional<FishingSpot> spot = place(view, world, x, y, z, now, true, player);
                    if (spot.isPresent()) {
                        announce(player, spot.get());
                        return;
                    }
                    break;
                }
            }
        }
    }

    /** Adds a spot centred on this surface block or a neighbour, if the rules allow one. */
    private Optional<FishingSpot> place(
            SpotWorld view, World world, int x, int y, int z, long now, boolean rest, Player by) {
        for (int[] offset : CENTRES) {
            int cx = x + offset[0];
            int cz = z + offset[1];
            if (spots.stream().anyMatch(spot -> spot.overlaps(world, cx, y, cz))
                    || (rest && isResting(world, cx, y, cz, now))) {
                continue;
            }
            Optional<SpotFamily> family = rules.familyAt(view, cx, y, cz);
            if (family.isPresent()) {
                Location center = new Location(world, cx + 0.5, y + 0.9, cz + 0.5);
                FishingSpot spot =
                        new FishingSpot(world, cx, y, cz, family.get(), now, now + lifetime(center, by));
                spot.seenAt = now;
                spots.add(spot);
                return Optional.of(spot);
            }
        }
        return Optional.empty();
    }

    /** A new spot never appears where one just was, so a small pool cannot hold a permanent spot. */
    private boolean isResting(World world, int x, int y, int z, long now) {
        long rest = (long) settings.restSeconds() * TICKS_PER_SECOND;
        return ended.stream().anyMatch(old -> now - old.at() < rest && old.spot().overlaps(world, x, y, z));
    }

    /** A random lifetime, with the best duration bonus of the players around. */
    private long lifetime(Location center, Player by) {
        int min = settings.minLifetimeSeconds();
        int spread = Math.max(0, settings.maxLifetimeSeconds() - min);
        double factor = best(center, by, this::durationFactor);
        return Math.round((min + random.nextInt(spread + 1)) * factor * TICKS_PER_SECOND);
    }

    /** The best factor of {@code by} and the players near {@code center}: bonuses never add up between players. */
    private double best(Location center, Player by, ToDoubleFunction<Player> factorOf) {
        double factor = factorOf.applyAsDouble(by);
        double radius = settings.nearRadius() * settings.nearRadius();
        for (Player player : players.get()) {
            if (player.getWorld().equals(center.getWorld())
                    && player.getLocation().distanceSquared(center) <= radius) {
                factor = Math.max(factor, factorOf.applyAsDouble(player));
            }
        }
        return factor;
    }

    private void announce(Player player, FishingSpot spot) {
        EffectUsedEvent.fire(player, "fishing_spot_new", spot.center(), List.of(), SpotRules.SIZE / 2.0);
    }

    private boolean isNear(FishingSpot spot, Location at) {
        return spot.world().equals(at.getWorld())
                && spot.center().distanceSquared(at) <= settings.nearRadius() * settings.nearRadius();
    }

    private static boolean isLiquid(SpotWorld view, int x, int y, int z) {
        return LIQUIDS.stream().anyMatch(liquid -> view.isLiquid(x, y, z, liquid));
    }

    private static double factor(List<ToDoubleFunction<Player>> bonuses, Player player) {
        return 1 + bonuses.stream().mapToDouble(bonus -> bonus.applyAsDouble(player)).sum();
    }
}

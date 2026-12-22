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
import org.bukkit.inventory.PlayerInventory;

/**
 * The Fishing Spots of the server ({@code docs/jobs/fishing.md}). Spots are shared, exist only near players and never
 * load a chunk. New ones only appear around a player holding a fishing rod. Everything runs from {@link #beat}, called
 * for each online player on the same tick.
 *
 * <p>Two spots a same player could see never start or end at the same moment: a new one waits for a quiet moment,
 * and its end is kept apart from the other ends.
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

    /** The wait between two starts or ends of spots near each other, in ticks. */
    private record Stagger(long min, long max) {}

    private final SpotRules rules;
    private final SpotSettings settings;
    private final Function<World, SpotWorld> worlds;
    private final Supplier<? extends Collection<? extends Player>> players;
    private final LongSupplier clock;
    private final Random random;

    private final List<FishingSpot> spots = new ArrayList<>();
    private final List<Ended> ended = new ArrayList<>();
    private final List<ToDoubleFunction<Player>> extraSpotBonuses = new ArrayList<>();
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
     * place, no overlap), except that it neither waits for a quiet moment nor minds that one just was here. Empty
     * when it cannot be there ({@link #problemAt} says why).
     */
    public Optional<FishingSpot> create(Player by, Location target) {
        World world = target.getWorld();
        SpotWorld view = worlds.apply(world);
        int x = target.getBlockX();
        int z = target.getBlockZ();
        if (!view.isLoaded(x, z)) {
            return Optional.empty();
        }
        int y = surfaceOf(view, x, target.getBlockY(), z);
        long now = clock.getAsLong();
        Stagger stagger = stagger(wanted(by.getLocation(), by));
        Optional<FishingSpot> spot = place(view, world, x, y, z, now, false, by, stagger);
        spot.ifPresent(created -> announce(by, created));
        return spot;
    }

    /**
     * Why {@link #create} would make no spot at this target, or empty when it would make one. Like it, it looks at the
     * neighbours too: the answer is the one of the place that came closest.
     */
    public Optional<SpotProblem> problemAt(Location target) {
        World world = target.getWorld();
        SpotWorld view = worlds.apply(world);
        int x = target.getBlockX();
        int z = target.getBlockZ();
        if (!view.isLoaded(x, z)) {
            return Optional.of(SpotProblem.NO_WATER);
        }
        int y = surfaceOf(view, x, target.getBlockY(), z);
        SpotProblem closest = null;
        for (int[] offset : CENTRES) {
            int cx = x + offset[0];
            int cz = z + offset[1];
            if (!rules.isLoaded(view, cx, cz)) {
                continue;
            }
            SpotProblem problem = rules.problemAt(view, cx, y, cz).orElse(null);
            if (problem == null) {
                if (!overlapsSpot(world, cx, y, cz)) {
                    return Optional.empty();
                }
                problem = SpotProblem.TAKEN;
            }
            if (closest == null || problem.compareTo(closest) > 0) {
                closest = problem;
            }
        }
        if (closest == null || (closest != SpotProblem.TAKEN && !isLiquid(view, x, y, z))) {
            return Optional.of(SpotProblem.NO_WATER);
        }
        return Optional.of(closest);
    }

    /** The surface of the liquid at a targeted block, which may be under it or just above it (a shore). */
    private static int surfaceOf(SpotWorld view, int x, int y, int z) {
        if (!isLiquid(view, x, y, z) && isLiquid(view, x, y - 1, z)) {
            y--;
        }
        for (int i = 0; i < MAX_CLIMB && isLiquid(view, x, y + 1, z); i++) {
            y++;
        }
        return y;
    }

    private boolean overlapsSpot(World world, int x, int y, int z) {
        return spots.stream().anyMatch(spot -> spot.overlaps(world, x, y, z));
    }

    /** Adds a bonus to how many spots a player has around them at the same time ({@code 2} = two more). */
    public void addExtraSpots(ToDoubleFunction<Player> bonus) {
        extraSpotBonuses.add(bonus);
    }

    /** Adds a bonus to how long spots around a player stay ({@code 0.2} = +20%). */
    public void addDurationBonus(ToDoubleFunction<Player> bonus) {
        durationBonuses.add(bonus);
    }

    /** Every extra-spot bonus of this player, added to {@code fishing.spots.per-area}. */
    public int extraSpots(Player player) {
        return (int) Math.round(sum(extraSpotBonuses, player));
    }

    /** 1 plus every duration bonus: the lifetime of a new spot is multiplied by it. */
    public double durationFactor(Player player) {
        return 1 + sum(durationBonuses, player);
    }

    /** The living spots, in the order they appeared. */
    List<FishingSpot> living() {
        return List.copyOf(spots);
    }

    /**
     * One beat for one player: ends old spots, draws the ones near them and, if they hold a fishing rod, adds one near
     * them when a place is free. Spots appear one by one: the first at once, then one every few seconds.
     */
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
        // Without a rod: no new spot and no water search.
        if (!holdsRod(player)) {
            return;
        }
        long wanted = wanted(at, player);
        if (takenPlaces(at, now) < wanted) {
            spawnNear(player, now, stagger(wanted));
        }
    }

    /** Any fishing rod, vanilla or Rune, in either hand. */
    private static boolean holdsRod(Player player) {
        PlayerInventory inventory = player.getInventory();
        return inventory.getItemInMainHand().getType() == Material.FISHING_ROD
                || inventory.getItemInOffHand().getType() == Material.FISHING_ROD;
    }

    /** How many spots there should be around this location. */
    private long wanted(Location at, Player by) {
        return settings.perArea() + Math.round(best(at, by, this::extraSpots));
    }

    /** The more spots are wanted, the shorter the wait, so that they all fit in. Never under the floor. */
    private Stagger stagger(long wanted) {
        double share = Math.min(1, (double) settings.perArea() / wanted);
        long min = Math.max(
                ticks(settings.staggerFloorSeconds()), Math.round(ticks(settings.staggerMinSeconds()) * share));
        long max = Math.max(min, Math.round(ticks(settings.staggerMaxSeconds()) * share));
        return new Stagger(min, max);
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
        long unseen = ticks(settings.unseenSeconds());
        for (FishingSpot spot : List.copyOf(spots)) {
            if (spot.endsAt() <= now || now - spot.seenAt > unseen) {
                end(spot, now);
            }
        }
        long memory = ticks(Math.max(
                Math.max(settings.restSeconds(), settings.gapSeconds()), settings.staggerMinSeconds()));
        ended.removeIf(old -> now - old.at() >= memory);
    }

    private void end(FishingSpot spot, long now) {
        spots.remove(spot);
        ended.add(new Ended(spot, now));
    }

    /**
     * The living spots near this location, plus the ones that just disappeared there: an ended spot keeps its own
     * place for the gap, without blocking the other free places.
     */
    private long takenPlaces(Location at, long now) {
        long gap = ticks(settings.gapSeconds());
        return spots.stream().filter(spot -> isNear(spot, at)).count()
                + ended.stream().filter(old -> now - old.at() < gap && isNear(old.spot(), at)).count();
    }

    /** Tries a few random columns around the player. A player with no water around costs little. */
    private void spawnNear(Player player, long now, Stagger stagger) {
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
                    Optional<FishingSpot> spot = place(view, world, x, y, z, now, true, player, stagger);
                    if (spot.isPresent()) {
                        announce(player, spot.get());
                        return;
                    }
                    break;
                }
            }
        }
    }

    /**
     * Adds a spot centred on this surface block or a neighbour, if the rules allow one. A {@code natural} spot also
     * respects the rest of a used place and waits for a quiet moment.
     */
    private Optional<FishingSpot> place(
            SpotWorld view, World world, int x, int y, int z, long now, boolean natural, Player by, Stagger stagger) {
        for (int[] offset : CENTRES) {
            int cx = x + offset[0];
            int cz = z + offset[1];
            Location center = new Location(world, cx + 0.5, y + 0.9, cz + 0.5);
            if (overlapsSpot(world, cx, y, cz)
                    || (natural && (isResting(world, cx, y, cz, now) || !isQuiet(center, now, stagger.min())))) {
                continue;
            }
            Optional<SpotFamily> family = rules.familyAt(view, cx, y, cz);
            if (family.isPresent()) {
                long endsAt = apartFromOtherEnds(center, now + lifetime(center, by), stagger.min());
                FishingSpot spot = new FishingSpot(world, cx, y, cz, family.get(), endsAt);
                spot.seenAt = now;
                spot.quietUntil = now + stagger.min() + random.nextInt((int) (stagger.max() - stagger.min()) + 1);
                spots.add(spot);
                return Optional.of(spot);
            }
        }
        return Optional.empty();
    }

    /** A new spot never appears where one just was, so a small pool cannot hold a permanent spot. */
    private boolean isResting(World world, int x, int y, int z, long now) {
        long rest = ticks(settings.restSeconds());
        return ended.stream().anyMatch(old -> now - old.at() < rest && old.spot().overlaps(world, x, y, z));
    }

    /** True when nothing around started or ended just now, and nothing is about to end. */
    private boolean isQuiet(Location center, long now, long gap) {
        return spots.stream()
                        .filter(spot -> sharesPlayers(spot, center))
                        .allMatch(spot -> now >= spot.quietUntil && spot.endsAt() - now >= gap)
                && ended.stream()
                        .filter(old -> sharesPlayers(old.spot(), center))
                        .allMatch(old -> now - old.at() >= gap);
    }

    /** Moves this end later until no spot around ends within {@code gap} ticks of it. */
    private long apartFromOtherEnds(Location center, long end, long gap) {
        long[] others = spots.stream()
                .filter(spot -> sharesPlayers(spot, center))
                .mapToLong(FishingSpot::endsAt)
                .sorted()
                .toArray();
        long apart = end;
        for (long other : others) {
            if (Math.abs(apart - other) < gap) {
                apart = other + gap;
            }
        }
        return apart;
    }

    /** True when one player could have both this spot and this place around them. */
    private boolean sharesPlayers(FishingSpot spot, Location center) {
        double reach = 2 * settings.nearRadius();
        return spot.world().equals(center.getWorld()) && spot.center().distanceSquared(center) <= reach * reach;
    }

    /** A random lifetime, with the best duration bonus of the players around. */
    private long lifetime(Location center, Player by) {
        int min = settings.minLifetimeSeconds();
        int spread = Math.max(0, settings.maxLifetimeSeconds() - min);
        double factor = best(center, by, this::durationFactor);
        return Math.round((min + random.nextInt(spread + 1)) * factor * TICKS_PER_SECOND);
    }

    private static long ticks(int seconds) {
        return (long) seconds * TICKS_PER_SECOND;
    }

    /** The best value of {@code by} and the players near {@code center}: bonuses never add up between players. */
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

    private static double sum(List<ToDoubleFunction<Player>> bonuses, Player player) {
        return bonuses.stream().mapToDouble(bonus -> bonus.applyAsDouble(player)).sum();
    }
}

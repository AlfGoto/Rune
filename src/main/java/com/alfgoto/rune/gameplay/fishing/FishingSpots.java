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
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.jspecify.annotations.Nullable;

/**
 * The Fishing Spots of the server ({@code docs/jobs/fishing.md}). Spots are shared, exist only near players and never
 * load a chunk. New ones only appear around a player holding a fishing rod, or another item of {@link #addSpotItem}.
 * Everything runs from {@link #beat}, called for each online player on the same tick.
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
    private final List<Predicate<ItemStack>> spotItems = new ArrayList<>();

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
     * Ends a spot at once, for every player (a thrown Trident). Its place then rests like after any end. False when
     * it is already gone.
     */
    public boolean end(FishingSpot spot) {
        long now = clock.getAsLong();
        if (spot.endsAt() <= now || !spots.contains(spot)) {
            return false;
        }
        end(spot, now);
        return true;
    }

    /** Another item that makes spots appear while held, like a fishing rod (the Trident). */
    public void addSpotItem(Predicate<ItemStack> item) {
        spotItems.add(item);
    }

    /**
     * Creates a spot where a player targets (the block they look at), for Chum. Same rules as any spot (size, depth,
     * place, no overlap), except that it neither waits for a quiet moment nor minds that one just was here. Empty
     * when it cannot be there.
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
        Stagger stagger = stagger(wanted(by.getLocation(), by));
        Optional<FishingSpot> spot = place(view, world, x, y, z, now, false, by, stagger);
        spot.ifPresent(created -> announce(by, created));
        return spot;
    }

    /**
     * Turns the spot at this location (a bobber) into a Golden Spot for {@code seconds}. It stays alive that long,
     * even if it was about to disappear. False when there is no spot there, or it is already golden.
     */
    public boolean makeGolden(Player by, Location location, int seconds) {
        long now = clock.getAsLong();
        Optional<FishingSpot> found = at(location).filter(spot -> !spot.isGolden(now));
        found.ifPresent(spot -> {
            long until = now + ticks(seconds);
            long end = spot.endsAt();
            if (end < until) {
                // The new end stays apart from the ends of the spots around.
                end = apartFromOtherEnds(spot, spot.center(), until, ticks(settings.staggerFloorSeconds()));
            }
            spot.turnGolden(until, end);
            EffectUsedEvent.fire(by, "golden_spot_new", spot.center(), List.of(), SpotRules.SIZE / 2.0);
        });
        return found.isPresent();
    }

    /** True when this location (a bobber) is in a Golden Spot. */
    public boolean isGolden(Location location) {
        long now = clock.getAsLong();
        return at(location).filter(spot -> spot.isGolden(now)).isPresent();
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
     * One beat for one player: ends old spots, draws the ones near them and, if they hold a fishing rod or another spot
     * item, adds one near them when a place is free. Spots appear one by one: the first at once, then one every few
     * seconds.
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
        // Without a rod or spot item: no new spot and no water search.
        if (!holdsSpotItem(player)) {
            return;
        }
        long wanted = wanted(at, player);
        if (takenPlaces(at, now) < wanted) {
            spawnNear(player, now, stagger(wanted));
        }
    }

    /** Any fishing rod (vanilla or Rune) or other spot item, in either hand. */
    private boolean holdsSpotItem(Player player) {
        PlayerInventory inventory = player.getInventory();
        return isSpotItem(inventory.getItemInMainHand()) || isSpotItem(inventory.getItemInOffHand());
    }

    private boolean isSpotItem(ItemStack stack) {
        return stack.getType() == Material.FISHING_ROD || spotItems.stream().anyMatch(item -> item.test(stack));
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
        String look = spot.isGolden(now) ? "golden_spot" : "fishing_spot_" + spot.family().id();
        EffectUsedEvent.fire(player, look, spot.center(), List.of(), SpotRules.SIZE / 2.0);
    }

    private void expire(long now) {
        long unseen = ticks(settings.unseenSeconds());
        for (FishingSpot spot : List.copyOf(spots)) {
            // A Golden Spot stays for its whole time, even with nobody near.
            if (spot.endsAt() <= now || (!spot.isGolden(now) && now - spot.seenAt > unseen)) {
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
            if (spots.stream().anyMatch(spot -> spot.overlaps(world, cx, y, cz))
                    || (natural && (isResting(world, cx, y, cz, now) || !isQuiet(center, now, stagger.min())))) {
                continue;
            }
            Optional<SpotFamily> family = rules.familyAt(view, cx, y, cz);
            if (family.isPresent()) {
                long endsAt = apartFromOtherEnds(null, center,now + lifetime(center, by), stagger.min());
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
    private long apartFromOtherEnds(@Nullable FishingSpot self, Location center, long end, long gap) {
        long[] others = spots.stream()
                .filter(spot -> spot != self && sharesPlayers(spot, center))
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
        // Lava has its own burst: a water splash would look wrong on it.
        String effect = spot.family() == SpotFamily.NETHER ? "fishing_spot_new_nether" : "fishing_spot_new";
        EffectUsedEvent.fire(player, effect, spot.center(), List.of(), SpotRules.SIZE / 2.0);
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

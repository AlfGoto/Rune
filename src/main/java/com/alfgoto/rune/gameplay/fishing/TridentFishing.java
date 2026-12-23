package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.GiveSubcommand;
import com.alfgoto.rune.gameplay.weapons.ThrownTridents;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * A thrown Trident that enters a Fishing Spot gives one catch at once and destroys the spot
 * ({@code docs/jobs/fishing/trident-fishing.md}). Water spots only, never a Golden Spot.
 */
final class TridentFishing implements ThrownTridents.FlightWatcher {

    /** The splash effect, drawn by {@code visuals.feedback}. */
    static final String SPLASH = "trident_fishing_splash";

    /** A trident moves up to about 3 blocks a tick: its path is checked this often, in blocks. */
    private static final double STEP = 0.25;

    private final FishingSpots spots;
    private final FishingLoot loot;
    private final CatchXpListener xp;
    private final RandomGenerator random;

    TridentFishing(FishingSpots spots, FishingLoot loot, CatchXpListener xp, RandomGenerator random) {
        this.spots = spots;
        this.loot = loot;
        this.xp = xp;
        this.random = random;
    }

    @Override
    public boolean moved(Player owner, Trident trident, Location from, Location to) {
        Optional<FishingSpot> spot = entered(from, to);
        if (spot.isEmpty() || !spots.end(spot.get())) {
            return false;
        }
        give(owner, spot.get());
        return true;
    }

    /** The first spot a trident may fish whose water this path goes into. */
    private Optional<FishingSpot> entered(Location from, Location to) {
        if (!from.getWorld().equals(to.getWorld())) {
            return Optional.empty();
        }
        Vector path = to.toVector().subtract(from.toVector());
        int steps = Math.max(1, (int) Math.ceil(path.length() / STEP));
        for (int i = 0; i <= steps; i++) {
            Location point = from.clone().add(path.clone().multiply((double) i / steps));
            Optional<FishingSpot> spot = spots.at(point)
                    // In the water, not just above it: the centre is a bit under the top of the surface block.
                    .filter(found -> point.getY() < found.center().getY() + 0.1)
                    .filter(found -> found.family().liquid() == Material.WATER && !spots.isGolden(point));
            if (spot.isPresent()) {
                return spot;
            }
        }
        return Optional.empty();
    }

    /** One catch with basic odds: no luck, no place bonus. Then the same events, XP and Quests as a rod catch. */
    private void give(Player owner, FishingSpot spot) {
        Location at = spot.center();
        EffectUsedEvent.fire(owner, SPLASH, at, List.of(), SpotRules.SIZE / 2.0);
        loot.roll(owner.getUniqueId(), spot.family(), 0, random).ifPresent(drop -> {
            ItemStack item = drop.icon().clone();
            new FishingCatchEvent(owner, drop, at).callEvent();
            xp.reward(owner, item, spot.family().id(), at, null);
            GiveSubcommand.give(owner, item);
        });
    }
}

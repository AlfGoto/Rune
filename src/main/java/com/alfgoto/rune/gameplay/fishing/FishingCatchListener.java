package com.alfgoto.rune.gameplay.fishing;

import java.util.Arrays;
import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.persistence.PersistentDataType;

/**
 * Replaces the vanilla catch by a {@link FishingLoot} roll: the item that flies out of the water is the result. Every
 * bite happens in a Fishing Spot ({@link FishingBiteListener}), so every catch is rolled, even if the spot just left.
 * Extra catches ({@link FishingLoot#extraCatches}) are more rolls, each with its own item. The rod is worn once, as
 * vanilla does for one reel-in.
 */
final class FishingCatchListener implements Listener {

    /** Radians between the flights of two catches, so that the items do not hide each other. */
    private static final double SPREAD = 0.12;

    private final FishingLoot loot;
    private final RandomGenerator random;
    private final NamespacedKey familyKey;

    /** {@code familyKey}: where the bite wrote its spot family on the bobber ({@link CatchXpListener}). */
    FishingCatchListener(FishingLoot loot, RandomGenerator random, NamespacedKey familyKey) {
        this.loot = loot;
        this.random = random;
        this.familyKey = familyKey;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCatch(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(event.getCaught() instanceof Item item)) {
            return;
        }
        Player player = event.getPlayer();
        Location bobber = event.getHook().getLocation();
        SpotFamily family = familyOf(event);
        double luck = loot.luck(player, bobber, family);
        loot.roll(player.getUniqueId(), family, luck, bobber, random).ifPresent(drop -> {
            item.setItemStack(drop.icon());
            player.getServer().getPluginManager()
                    .callEvent(new FishingCatchEvent(player, drop, bobber));
        });
    }

    // MONITOR: nobody cancels the catch after this.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onExtraCatches(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(event.getCaught() instanceof Item first)) {
            return;
        }
        Player player = event.getPlayer();
        Location bobber = event.getHook().getLocation();
        SpotFamily family = familyOf(event);
        double luck = loot.luck(player, bobber, family);
        int extras = loot.extraCatches(player, random);
        for (int i = 0; i < extras; i++) {
            // One on each side of the first item.
            double turn = i == 0 ? SPREAD : -SPREAD;
            loot.roll(player.getUniqueId(), family, luck, bobber, random)
                    .ifPresent(drop -> {
                        Item item = bobber.getWorld().dropItem(bobber, drop.icon());
                        item.setPickupDelay(first.getPickupDelay());
                        item.setVelocity(CatchArc.velocity(bobber, player.getLocation()).rotateAroundY(turn));
                        player.getServer().getPluginManager().callEvent(new FishingCatchEvent(
                                player, drop, bobber, new FishingCatchEvent.Extra(event, item)));
                    });
        }
    }

    /** The family of the spot of the bite. Water when the bobber has none. */
    private SpotFamily familyOf(PlayerFishEvent event) {
        String id = event.getHook().getPersistentDataContainer().get(familyKey, PersistentDataType.STRING);
        return Arrays.stream(SpotFamily.values())
                .filter(family -> family.id().equals(id))
                .findFirst()
                .orElse(SpotFamily.OCEAN);
    }
}

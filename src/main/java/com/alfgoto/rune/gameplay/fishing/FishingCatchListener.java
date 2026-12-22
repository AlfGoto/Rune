package com.alfgoto.rune.gameplay.fishing;

import java.util.random.RandomGenerator;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;

/**
 * Replaces the vanilla catch by a {@link FishingLoot} roll: the item that flies out of the water is the result. Every
 * bite happens in a Fishing Spot ({@link FishingBiteListener}), so every catch is rolled, even if the spot just left.
 */
final class FishingCatchListener implements Listener {

    private final FishingLoot loot;
    private final RandomGenerator random;

    FishingCatchListener(FishingLoot loot, RandomGenerator random) {
        this.loot = loot;
        this.random = random;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCatch(PlayerFishEvent event) {
        if (event.getState() != PlayerFishEvent.State.CAUGHT_FISH || !(event.getCaught() instanceof Item item)) {
            return;
        }
        Player player = event.getPlayer();
        Location bobber = event.getHook().getLocation();
        loot.roll(player.getUniqueId(), loot.luck(player, bobber), bobber, random).ifPresent(drop -> {
            item.setItemStack(drop.icon());
            player.getServer().getPluginManager()
                    .callEvent(new FishingCatchEvent(player, drop, bobber));
        });
    }
}

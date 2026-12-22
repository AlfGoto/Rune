package com.alfgoto.rune.gameplay.fishing;

import java.util.Set;
import java.util.random.RandomGenerator;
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
 */
final class FishingCatchListener implements Listener {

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
        // No Nether fish yet: in lava the fish share goes to the other kinds (docs/jobs/fishing/lava-fishing.md).
        String family = event.getHook().getPersistentDataContainer().get(familyKey, PersistentDataType.STRING);
        Set<FishingLoot.Kind> skipped =
                SpotFamily.NETHER.id().equals(family) ? Set.of(FishingLoot.Kind.FISH) : Set.of();
        double luck = loot.luck(player, event.getHook().getLocation());
        loot.roll(player.getUniqueId(), luck, random, skipped).ifPresent(drop -> {
            item.setItemStack(drop.icon());
            player.getServer().getPluginManager()
                    .callEvent(new FishingCatchEvent(player, drop, event.getHook().getLocation()));
        });
    }
}

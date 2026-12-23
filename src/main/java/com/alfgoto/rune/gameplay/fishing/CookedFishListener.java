package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockCookEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.potion.PotionEffect;

/** Keeps the kind and size of a fish through cooking, and gives the effect of a cooked one when eaten. */
final class CookedFishListener implements Listener {

    private final SizedFish fish;
    private final ItemRegistry items;

    CookedFishListener(SizedFish fish, ItemRegistry items) {
        this.fish = fish;
        this.items = items;
    }

    /**
     * Furnace, smoker and campfire. Our recipes already give the right result, but a block that just cooked a plain
     * cod keeps using the vanilla recipe (it matches any cod), which would lose the size.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCook(BlockCookEvent event) {
        items.of(event.getSource())
                .flatMap(item -> fish.of(item.id()))
                .ifPresent(found -> event.setResult(items.create(items.get(found.cookedItemId()), 1)));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        items.of(event.getItem()).map(RuneItem::id).flatMap(fish::cookedOf).ifPresent(found -> {
            SizedFish.Meal meal = fish.meal(found);
            event.getPlayer()
                    .addPotionEffect(new PotionEffect(meal.effect(), meal.seconds() * 20, meal.level() - 1));
        });
    }
}

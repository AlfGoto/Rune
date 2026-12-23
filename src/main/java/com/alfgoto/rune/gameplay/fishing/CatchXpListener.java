package com.alfgoto.rune.gameplay.fishing;

import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.Catch;
import com.alfgoto.rune.gameplay.jobs.Job;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.Optional;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.Nullable;

/**
 * Fishing XP for every catch in a Fishing Spot ({@code docs/jobs/fishing.md}, "Job XP"). The bite remembers its
 * spot on the bobber: the spot may disappear before the player reels in.
 */
final class CatchXpListener implements Listener {

    /** Job id (registered by {@code content.jobs.FishingJobModule}). */
    static final String JOB = "fishing";

    private final FishingSpots spots;
    private final CatchSettings settings;
    private final Function<ItemStack, Optional<RuneItem>> itemOf;
    private final Function<ItemStack, Optional<Rarity>> blueprintRarity;
    private final JobRegistry jobs;
    private final JobProgress progress;
    private final NamespacedKey familyKey;

    /**
     * {@code itemOf} gives the plugin item of a stack, empty for a vanilla one. {@code blueprintRarity} gives the Rarity
     * of a Blueprint stack (the one of the item it unlocks), empty for other stacks.
     */
    CatchXpListener(
            FishingSpots spots,
            CatchSettings settings,
            Function<ItemStack, Optional<RuneItem>> itemOf,
            Function<ItemStack, Optional<Rarity>> blueprintRarity,
            JobRegistry jobs,
            JobProgress progress,
            NamespacedKey familyKey) {
        this.spots = spots;
        this.settings = settings;
        this.itemOf = itemOf;
        this.blueprintRarity = blueprintRarity;
        this.jobs = jobs;
        this.progress = progress;
        this.familyKey = familyKey;
    }

    /** Where a bite writes its spot family on the bobber. */
    static NamespacedKey familyKey(Plugin plugin) {
        return new NamespacedKey(plugin, "spot_family");
    }

    // MONITOR: after FishingBiteListener cancelled the bites outside a spot, and after the loot was swapped.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.BITE) {
            spots.at(event.getHook().getLocation()).ifPresent(spot -> event.getHook()
                    .getPersistentDataContainer()
                    .set(familyKey, PersistentDataType.STRING, spot.family().id()));
        } else if (event.getState() == PlayerFishEvent.State.CAUGHT_FISH && event.getCaught() instanceof Item item) {
            reward(event, item.getItemStack());
        }
    }

    /** An extra catch counts like the first one: its own XP, Quests and Mastery. */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onExtraCatch(FishingCatchEvent event) {
        FishingCatchEvent.Extra extra = event.extra();
        if (extra != null) {
            reward(extra.reel(), extra.item().getItemStack());
        }
    }

    private void reward(PlayerFishEvent event, ItemStack stack) {
        Player player = event.getPlayer();
        String family = event.getHook().getPersistentDataContainer().get(familyKey, PersistentDataType.STRING);
        EquipmentSlot hand = event.getHand();
        ItemStack rod = player.getInventory().getItem(hand == null ? EquipmentSlot.HAND : hand);
        reward(player, stack, family, event.getHook().getLocation(), rod);
    }

    /**
     * XP and the Job Action of one catch. {@code family} is the id of the spot family, {@code null} when the catch was
     * in no spot (nothing is given). {@code rod} is {@code null} when no rod made it (a Trident).
     */
    void reward(Player player, ItemStack stack, @Nullable String family, Location at, @Nullable ItemStack rod) {
        Optional<Job> job = jobs.registry().find(JOB);
        if (family == null || job.isEmpty() || player.getGameMode() == GameMode.CREATIVE) {
            return;
        }
        Optional<RuneItem> plugin = itemOf.apply(stack);
        boolean junk = plugin.map(known -> settings.junkIds().contains(known.id()))
                .orElseGet(() -> settings.junkItems().contains(stack.getType())
                        && stack.getEnchantments().isEmpty());
        Rarity rarity = blueprintRarity.apply(stack)
                .orElseGet(() -> plugin.map(RuneItem::rarity).orElse(Rarity.COMMON));
        Catch caught = new Catch(stack, rarity, junk, family);
        double xp = settings.xp(caught.rarity(), junk);
        progress.addJobXp(player.getUniqueId(), job.get(), xp);
        Bukkit.getPluginManager().callEvent(JobActionEvent.caught(player, job.get(), xp, at, rod, caught));
    }
}

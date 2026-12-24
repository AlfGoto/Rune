package com.alfgoto.rune.content.quests;

import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.quests.QuestObjective;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.quests.QuestsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

/**
 * The four Archery Quest Types of {@code docs/jobs/combat-archery.md} (Q41): Hunt, Weapon, Variety, Distance.
 * Only kills that gave full Archery XP count (not spawner mobs, not repeated kills in one spot).
 */
@AutoService(RuneModule.class)
public final class ArcheryQuestsModule implements RuneModule {

    /** Hunt: "kill 20 skeletons" (skeleton, stray, bogged; the Wither Skeleton does not count). */
    static final Set<EntityType> SKELETONS = Set.of(EntityType.SKELETON, EntityType.STRAY, EntityType.BOGGED);

    /** Weapon: "30 kills with the Hunter's Bow". */
    static final String WEAPON_ITEM_ID = "hunters_bow";

    @Override
    public void enable(RuneContext ctx) {
        QuestTypeRegistry types = ctx.get(QuestTypeRegistry.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        List<Integer> distances = distances(ctx);
        types.register(new QuestType(
                        "archery_hunt",
                        CombatJobsModule.ARCHERY,
                        size(ctx, "archery_hunt"),
                        event -> isFullKill(event) && SKELETONS.contains(event.mob()))
                .shownAs(Material.SKELETON_SKULL));
        types.register(new QuestType(
                        "archery_weapon",
                        CombatJobsModule.ARCHERY,
                        size(ctx, "archery_weapon"),
                        event -> isFullKill(event)
                                && CoreQuestsModule.isHeldItem(items, event.tool(), WEAPON_ITEM_ID))
                .shownAsRuneItem(WEAPON_ITEM_ID));
        types.register(new QuestType(
                        "archery_variety",
                        CombatJobsModule.ARCHERY,
                        size(ctx, "archery_variety"),
                        ArcheryQuestsModule::isFullKill)
                .distinctBy(event -> event.mob().name())
                .shownAs(Material.ZOMBIE_HEAD));
        types.register(new QuestType(
                        "archery_distance",
                        CombatJobsModule.ARCHERY,
                        size(ctx, "archery_distance"),
                        QuestObjective.byTier((event, tier) ->
                                isFullKill(event) && isFarEnough(event, distances.get(tier.ordinal()))))
                .namedWith(tier -> String.valueOf(distances.get(tier.ordinal())))
                .shownAs(Material.SPYGLASS));
    }

    /** A kill of a known mob type that gave full XP. */
    static boolean isFullKill(JobActionEvent event) {
        return event.mob() != null && event.fullXp();
    }

    /** The player is at least {@code blocks} away from where the mob died (same world). */
    static boolean isFarEnough(JobActionEvent event, double blocks) {
        Location spot = event.location();
        Player player = event.player();
        if (spot == null || player == null || !spot.getWorld().equals(player.getWorld())) {
            return false;
        }
        return spot.distanceSquared(player.getLocation()) >= blocks * blocks;
    }

    /** Distance Quest: the blocks of each Quest Tier, {@code quests.archery-distances} in config.yml. */
    private static List<Integer> distances(RuneContext ctx) {
        String path = "quests.archery-distances";
        List<Integer> distances = ctx.plugin().getConfig().getIntegerList(path);
        if (distances.size() != Rarity.normal().size()) {
            throw new IllegalStateException(
                    "config.yml key " + path + " needs " + Rarity.normal().size() + " numbers, got " + distances);
        }
        return distances;
    }

    /** Base size from {@code quests.archery-sizes.<id>} in config.yml. */
    private static int size(RuneContext ctx, String id) {
        String path = "quests.archery-sizes." + id;
        if (!ctx.plugin().getConfig().isInt(path)) {
            throw new IllegalStateException("Missing config.yml key: " + path);
        }
        return ctx.plugin().getConfig().getInt(path);
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(QuestsModule.class, ItemsModule.class, CombatJobsModule.class);
    }
}

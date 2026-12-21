package com.alfgoto.rune.content.quests;

import com.alfgoto.rune.content.jobs.CombatJobsModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.quests.QuestAction;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.quests.QuestsModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;

/**
 * The Combat Quest Types of {@code docs/jobs/combat-archery.md} (Q41): Hunt, Weapon, Variety.
 * They only count kills that gave full XP ({@link JobActionEvent#fullXp()}: no spawner, no repeated kills).
 * The Archery Quest Types (Hunt, Weapon, Distance) are separate tickets.
 */
@AutoService(RuneModule.class)
public final class CombatQuestsModule implements RuneModule {

    /** Hunt: "kill 20 zombies". */
    static final EntityType HUNT_MOB = EntityType.ZOMBIE;

    /** Weapon: "30 kills with the Flint Sword". */
    static final String WEAPON_ITEM_ID = "flint_sword";

    @Override
    public void enable(RuneContext ctx) {
        QuestTypeRegistry types = ctx.get(QuestTypeRegistry.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        types.register(new QuestType(
                        "combat_hunt",
                        CombatJobsModule.COMBAT,
                        size(ctx, "combat_hunt"),
                        event -> isFullKill(event) && event.mob() == HUNT_MOB)
                .counting(QuestAction.KILL)
                .shownAs(Material.ROTTEN_FLESH));
        types.register(new QuestType(
                        "combat_weapon",
                        CombatJobsModule.COMBAT,
                        size(ctx, "combat_weapon"),
                        event -> isFullKill(event)
                                && CoreQuestsModule.isHeldItem(items, event.tool(), WEAPON_ITEM_ID))
                .counting(QuestAction.KILL)
                .shownAsRuneItem(WEAPON_ITEM_ID));
        // Variety: "kill N different mob types"; each mob type counts once per Quest, capped.
        types.register(new QuestType(
                        "combat_variety",
                        CombatJobsModule.COMBAT,
                        size(ctx, "combat_variety"),
                        CombatQuestsModule::isFullKill)
                .distinctBy(event -> event.mob().name())
                .cappedAt(size(ctx, "combat_variety_max"))
                .counting(QuestAction.KILL)
                .shownAs(Material.SKELETON_SKULL));
    }

    /** A kill that gave full XP (not a spawner or repeated kill). */
    static boolean isFullKill(JobActionEvent event) {
        return event.mob() != null && event.fullXp();
    }

    /** Base size from {@code quests.combat-sizes.<id>} in config.yml. */
    private static int size(RuneContext ctx, String id) {
        String path = "quests.combat-sizes." + id;
        if (!ctx.plugin().getConfig().isInt(path)) {
            throw new IllegalStateException("Missing config.yml key: " + path);
        }
        return ctx.plugin().getConfig().getInt(path);
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(QuestsModule.class, JobsModule.class, ItemsModule.class, CombatJobsModule.class);
    }
}

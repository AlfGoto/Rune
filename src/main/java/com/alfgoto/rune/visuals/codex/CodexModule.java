package com.alfgoto.rune.visuals.codex;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
import com.alfgoto.rune.gameplay.caches.CacheDrops;
import com.alfgoto.rune.gameplay.caches.CachesModule;
import com.alfgoto.rune.gameplay.crafting.CraftingModule;
import com.alfgoto.rune.gameplay.crafting.RecipeBook;
import com.alfgoto.rune.gameplay.items.Codex;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobRegistry;
import com.alfgoto.rune.gameplay.jobs.JobUnlocks;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.quests.QuestBook;
import com.alfgoto.rune.gameplay.quests.QuestsModule;
import com.alfgoto.rune.gameplay.runes.PlayerCapacity;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.visuals.menu.MenuModule;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The Rune Codex menus: clicking the Codex opens the main menu, which leads to the Jobs page. */
@AutoService(RuneModule.class)
public final class CodexModule implements RuneModule {

    /** Same default as the Unlock Tree: the last Job Level checked for Milestone Caches. */
    static final int DEFAULT_MAX_LEVEL = 50;

    @Override
    public void enable(RuneContext ctx) {
        RecipeBook recipes = ctx.get(RecipeBook.class);
        Blueprints blueprints = ctx.get(Blueprints.class);
        ItemRegistry itemRegistry = ctx.get(ItemRegistry.class);
        CacheDrops cacheDrops = new CacheDrops(ctx.config().caches());
        int maxLevel = Math.max(1, ctx.plugin().getConfig().getInt("unlock-tree.max-level", DEFAULT_MAX_LEVEL));
        CodexMenus menus = new CodexMenus(
                ctx.get(JobRegistry.class).registry(),
                ctx.get(JobProgress.class),
                ctx.get(PlayerCapacity.class),
                ctx.get(QuestBook.class),
                ctx.config(),
                ctx.get(PlayerLoadout.class),
                ctx.get(RuneRegistry.class),
                itemRegistry,
                job -> JobUnlocks.build(
                        job,
                        recipes.all(),
                        ctx.config().blueprints().milestones(),
                        blueprints::find,
                        cacheDrops::milestone,
                        itemRegistry::get,
                        maxLevel));
        ctx.listen(new CodexClickListener(ctx.plugin(), ctx.get(Codex.class), menus));
        ctx.listen(new GearLoadoutListener(
                ctx.plugin(),
                ctx.get(ToolLoadout.class),
                ctx.get(ItemRegistry.class),
                ctx.get(RuneRegistry.class)));
        ctx.listen(new QuestsMenuRefresher());
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, JobsModule.class, QuestsModule.class, RunesModule.class, MenuModule.class,
                CraftingModule.class, BlueprintsModule.class, CachesModule.class);
    }
}

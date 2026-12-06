package com.alfgoto.rune.content.quests;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.content.places.CorePlacesModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.jobs.JobActionEvent;
import com.alfgoto.rune.gameplay.places.PlaceDetector;
import com.alfgoto.rune.gameplay.places.PlacesModule;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.quests.QuestsModule;
import com.google.auto.service.AutoService;
import java.util.Locale;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;

/**
 * The four Farming Quest Types of {@code docs/jobs/farming.md}: Collect, Place, Variety, Tool.
 * A Job Action is only fired for a harvest that gave full XP, so bone-meal crops never count.
 */
@AutoService(RuneModule.class)
public final class FarmingQuestsModule implements RuneModule {

    /** Collect: "harvest carrots". */
    static final Material COLLECT_CROP = Material.CARROTS;

    /** Place: "harvest crops in a Jungle". */
    static final String PLACE_ID = "jungle";

    /** Tool: "harvest crops with a Copper Hoe". */
    static final String TOOL_ID = "copper_hoe";

    /** Variety: a Tier cannot ask for more different crops than this. */
    static final int MAX_VARIETY = 12;

    @Override
    public void enable(RuneContext ctx) {
        QuestTypeRegistry types = ctx.get(QuestTypeRegistry.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        PlaceDetector places = ctx.get(PlaceDetector.class);
        types.register(new QuestType("farm_collect", CoreJobs.FARMING, 64, event -> isCollectCrop(event.block()))
                .shownAs(Material.CARROT));
        types.register(new QuestType(
                        "farm_place",
                        CoreJobs.FARMING,
                        40,
                        event -> CoreQuestsModule.isInPlace(places, event, PLACE_ID))
                .shownAs(Material.COCOA_BEANS));
        types.register(new QuestType("farm_variety", CoreJobs.FARMING, 5, event -> event.block() != null)
                .distinctBy(FarmingQuestsModule::cropKey)
                .cappedAt(MAX_VARIETY)
                .shownAs(Material.WHEAT));
        types.register(new QuestType(
                        "farm_tool",
                        CoreJobs.FARMING,
                        100,
                        event -> CoreQuestsModule.isHeldItem(items, event.tool(), TOOL_ID))
                .shownAsRuneItem(TOOL_ID));
    }

    static boolean isCollectCrop(Block block) {
        return block != null && block.getType() == COLLECT_CROP;
    }

    /** The crop a harvested block belongs to, or null when there is no block. */
    static String cropKey(JobActionEvent event) {
        return event.block() == null ? null : event.block().getType().name().toLowerCase(Locale.ROOT);
    }

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                QuestsModule.class,
                CoreJobsModule.class,
                ItemsModule.class,
                PlacesModule.class,
                CorePlacesModule.class);
    }
}

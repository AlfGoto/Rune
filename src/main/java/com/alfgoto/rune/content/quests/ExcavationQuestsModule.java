package com.alfgoto.rune.content.quests;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.content.places.CorePlacesModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.places.PlaceDetector;
import com.alfgoto.rune.gameplay.places.PlacesModule;
import com.alfgoto.rune.gameplay.quests.QuestType;
import com.alfgoto.rune.gameplay.quests.QuestTypeRegistry;
import com.alfgoto.rune.gameplay.quests.QuestsModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.block.Block;

/**
 * The four Excavation Quest Types of {@code docs/jobs/excavation.md}: Collect, Place, Variety, Tool.
 * Like every block Quest, they only count natural blocks (the ones that gave full Excavation XP).
 * There is no archaeology Quest and no Find Quest.
 */
@AutoService(RuneModule.class)
public final class ExcavationQuestsModule implements RuneModule {

    /** Collect: "dig 200 sand" (sand and red sand). */
    static final Set<Material> COLLECT_BLOCKS = Set.of(Material.SAND, Material.RED_SAND);

    /** Place: "dig 100 blocks in a Desert". */
    static final String PLACE_ID = "desert";

    /** Tool: "dig 300 blocks with a Copper Shovel". */
    static final String TOOL_ITEM_ID = "copper_shovel";

    @Override
    public void enable(RuneContext ctx) {
        QuestTypeRegistry types = ctx.get(QuestTypeRegistry.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        PlaceDetector places = ctx.get(PlaceDetector.class);
        types.register(new QuestType("dig_collect", CoreJobs.EXCAVATION, 200, event -> isCollectBlock(event.block())));
        types.register(new QuestType(
                "dig_place", CoreJobs.EXCAVATION, 100, event -> CoreQuestsModule.isInPlace(places, event, PLACE_ID)));
        // Variety: "dig 6 different block types"; each block type counts once per Quest.
        types.register(new QuestType("dig_variety", CoreJobs.EXCAVATION, 6, event -> event.block() != null)
                .distinctBy(event -> event.block().getType().name()));
        types.register(new QuestType(
                "dig_tool",
                CoreJobs.EXCAVATION,
                300,
                event -> CoreQuestsModule.isHeldItem(items, event.tool(), TOOL_ITEM_ID)));
    }

    static boolean isCollectBlock(Block block) {
        return block != null && COLLECT_BLOCKS.contains(block.getType());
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

package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/** The hidden test rod, until the real Rune rods exist (docs/jobs/fishing.md, "Rods"). */
@AutoService(RuneModule.class)
public final class TestFishingRodModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        // 6 durability: in vanilla, reeling in from the ground costs 2, so three reels break it.
        ctx.get(ItemRegistry.class)
                .register(RuneItem.tool(
                        "test_fishing_rod",
                        Rarity.COMMON,
                        ToolKind.FISHING_ROD,
                        "reed_rod",
                        new ToolSpec(0, null, 6, 2, 12, null)));
    }
}

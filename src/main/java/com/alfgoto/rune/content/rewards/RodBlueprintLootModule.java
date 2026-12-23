package com.alfgoto.rune.content.rewards;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.registry.TestContent;
import com.alfgoto.rune.gameplay.blueprints.BlueprintReward;
import com.alfgoto.rune.gameplay.blueprints.Blueprints;
import com.alfgoto.rune.gameplay.blueprints.BlueprintsModule;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.FishingLootModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Rod Blueprints in the fishing loot (docs/jobs/fishing/rod-blueprints.md). One entry per Rarity: it gives a Blueprint
 * of a rod of that Rarity the player has not unlocked. A rod is in the pool as soon as its Blueprint is registered.
 */
@AutoService(RuneModule.class)
public final class RodBlueprintLootModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(FishingLootModule.class, BlueprintsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        FishingLoot loot = ctx.get(FishingLoot.class);
        Blueprints blueprints = ctx.get(Blueprints.class);
        for (Rarity rarity : Rarity.values()) {
            double odds = ctx.plugin().getConfig().getDouble("fishing.loot.blueprint-odds." + rarity.id());
            if (odds > 0) {
                loot.add(
                        FishingLoot.Kind.BLUEPRINTS,
                        new BlueprintReward(blueprints, blueprint -> blueprints.resultOf(blueprint.id())
                                .filter(item -> item.rarity() == rarity && isRod(item))
                                .isPresent()),
                        odds,
                        rarity);
            }
        }
    }

    private static boolean isRod(RuneItem item) {
        return !TestContent.isTest(item.id())
                && item.toolSpec().map(ToolSpec::kind).orElse(null) == ToolKind.FISHING_ROD;
    }
}

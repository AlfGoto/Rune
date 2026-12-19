package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.runes.WormFormModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The God Emperor of Sand / Dieu-Empereur des sables (docs/jobs/excavation.md, D24): Legendary, diamond tier shovel,
 * no recipe (found in loot only, see config {@code structure-loot}). Its Trait is Worm Form at the toggle Rank:
 * right-click turns it on, right-click again turns it off. The effect is {@link WormFormModule}'s (no copy of its
 * code); this module only registers the item with the Trait {@link WormFormModule#RELIC_ID}. Numbers (toggle Rank,
 * speed, cooldown): config {@code runes.worm_form}.
 */
@AutoService(RuneModule.class)
public final class GodEmperorOfSandModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        double toggleRank = ctx.config().runeNumber("worm_form", "toggle-rank").getAsDouble();
        ctx.get(ItemRegistry.class).register(RuneItem.tool("god_emperor_of_sand", Rarity.LEGENDARY, ToolKind.SHOVEL,
                "god_emperor_of_sand",
                ToolSpec.DEFAULT.withTrait("god_emperor_of_sand", 0,
                        TraitBinding.always(WormFormModule.RELIC_ID, toggleRank))
                        .withParticles(RelicLooks.GOD_EMPEROR)));
    }
}

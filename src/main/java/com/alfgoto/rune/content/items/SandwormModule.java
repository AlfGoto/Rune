package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.veins.MultiBreak;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Sandworm (docs/jobs/excavation.md): Legendary, diamond tier shovel, no recipe (found in loot only, see config
 * {@code structure-loot}). This module registers the item and starts its tunnel ({@link SandwormListener}). Numbers:
 * config {@code traits.sandworm}.
 */
@AutoService(RuneModule.class)
public final class SandwormModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, TriggersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        int length = (int) config.traitNumber("sandworm", "length", 16);
        double cooldown = config.traitNumber("sandworm", "cooldown_seconds", 20);
        items.register(RuneItem.tool("sandworm", Rarity.LEGENDARY, ToolKind.SHOVEL, "sandworm",
                ToolSpec.DEFAULT.withTrait("sandworm", 0,
                        TraitBinding.always(SandwormListener.EFFECT_ID, 1) /* on/off flag */)
                        .described("length", length)
                        .described("cooldown", cooldown)
                        .withParticles(RelicLooks.SANDWORM)));
        SandwormListener sandworm = new SandwormListener(
                items,
                ctx.get(ToolLoadout.class),
                new MultiBreak(ctx.get(Triggers.class)),
                ctx.get(BrokenToolListener.class)::isBroken,
                length,
                cooldown);
        ctx.listen(sandworm);
        ctx.get(Triggers.class).addClickUse(sandworm::hasTunnel);
    }
}

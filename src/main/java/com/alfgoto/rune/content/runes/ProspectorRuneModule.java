package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.finds.FindChance;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Material;

/**
 * Prospector (docs/jobs/excavation.md): Uncommon, shovel. It binds the {@code find_chance} Effect
 * ({@link FindChance#ID}): +15% Find chance per Rank, stacked with the Prospector's Shovel Trait. the Find engine reads
 * the stacked percent, so the Effect itself does nothing. Numbers: config {@code runes.prospector}.
 */
@AutoService(RuneModule.class)
public final class ProspectorRuneModule implements RuneModule {

    static final String ID = "prospector";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var base = ctx.config().runeNumber(ID, "base");
        var perRank = ctx.config().runeNumber(ID, "per-rank");
        var maxRank = ctx.config().runeNumber(ID, "max-rank");
        if (base.isEmpty() || perRank.isEmpty() || maxRank.isEmpty()) {
            ctx.logger().severe("Config 'runes." + ID + "' needs base, per-rank and max-rank numbers. Rune '" + ID
                    + "' is not registered.");
            return;
        }
        // The id is the shared find_chance id: FindChance adds up every source with it (Stacking).
        Effect<RuneBlockBreakEvent> effect = ctx.get(EffectRegistry.class)
                .register(Effect.builder(FindChance.ID, EffectTriggers.BLOCK_BREAK).does(context -> {}));
        // Model: assets/rune/items/prospector.json, layered with the Rank (docs/art-direction.md, "Runes").
        ctx.get(RuneRegistry.class)
                .register(new Rune(
                        new RuneItem(ID, Rarity.UNCOMMON, Material.PAPER, ID),
                        effect.with(
                                base.getAsDouble(),
                                perRank.getAsDouble(),
                                (int) Math.max(1, maxRank.getAsDouble())),
                        Set.of(Fit.SHOVEL)));
    }
}

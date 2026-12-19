package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;
import org.bukkit.Bukkit;
import org.jspecify.annotations.Nullable;

/**
 * The two helmet water Runes (D18, D46): Respiration and Aqua Affinity, both Uncommon. Plain attributes, no
 * enchantment on any item ({@link WaterAttributesListener}). Numbers: config, "runes.respiration" and
 * "runes.aqua_affinity".
 */
@AutoService(RuneModule.class)
public final class HelmetWaterRunesModule implements RuneModule {

    public static final String RESPIRATION = "respiration";
    public static final String AQUA_AFFINITY = "aqua_affinity";

    private @Nullable WaterAttributesListener listener;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, ActiveEffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var oxygenPerRank = ctx.config().runeNumber(RESPIRATION, "oxygen-per-rank");
        var submergedBonus = ctx.config().runeNumber(AQUA_AFFINITY, "submerged-mining-bonus");
        boolean respiration = RuneSpec.configured(ctx, RESPIRATION)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.HELMET))
                .require("oxygen-per-rank")
                .register()
                .isPresent();
        // On/off: Max Rank 1, fixed Capacity Cost 1.
        boolean aquaAffinity = RuneSpec.configured(ctx, AQUA_AFFINITY)
                .rarity(Rarity.UNCOMMON)
                .fits(Set.of(Fit.HELMET))
                .capacityCost(1)
                .require("submerged-mining-bonus")
                .register()
                .isPresent();
        if (!respiration && !aquaAffinity) {
            return;
        }
        listener = new WaterAttributesListener(
                new AttributeLayers(ctx.plugin()),
                ctx.get(ActiveEffects.class),
                respiration ? oxygenPerRank.getAsDouble() : 0,
                aquaAffinity ? submergedBonus.getAsDouble() : 0);
        ctx.listen(listener);
    }

    @Override
    public void disable() {
        if (listener != null) {
            Bukkit.getOnlinePlayers().forEach(listener::clear);
        }
    }
}

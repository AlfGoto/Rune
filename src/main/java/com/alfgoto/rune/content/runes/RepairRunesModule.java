package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.durability.RepairRunes;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The general repair Runes: Mending (Rare) and Renewal (Epic). They fit every Rune Tool and every Rune Armor piece,
 * never the player. The work is done by {@link RepairRunes}. Numbers: config.yml, "runes.mending" / "runes.renewal".
 */
@AutoService(RuneModule.class)
public final class RepairRunesModule implements RuneModule {

    private static final Set<Fit> GEAR = Set.of(
            Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE, Fit.HELMET, Fit.CHESTPLATE, Fit.LEGGINGS, Fit.BOOTS);

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        register(ctx, RepairRunes.MENDING, Rarity.RARE, false);
        register(ctx, RepairRunes.RENEWAL, Rarity.EPIC, true);
    }

    private static void register(RuneContext ctx, String id, Rarity rarity, boolean needsSeconds) {
        // The repair is done by RepairRunes; the Rune only names the value. No logo yet: the model is the plain
        // Rarity plate with the Rank, until Alfred makes the logo.
        RuneSpec spec = RuneSpec.configured(ctx, id).rarity(rarity).fits(GEAR);
        if (needsSeconds) {
            spec.describe("seconds");
        }
        spec.register();
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * Multishot (docs/jobs/combat-archery.md): Rare, +1 extra projectile per Rank, no Max Rank. It only gives the value;
 * {@code gameplay.weapons.MultishotListener} spawns the extra arrows of a bow, and {@code content.items.WandBeams} the
 * extra beams of a wand. It also fits what Boomerang fits (tools and sword-like weapons): {@code BoomerangModule}
 * throws the extra copies, and without Boomerang it does nothing there. Numbers: config {@code runes.multishot}.
 */
@AutoService(RuneModule.class)
public final class MultishotRuneModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, Multishot.EFFECT)
                .maxRankOptional()
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.BOW_LIKE, Fit.SWORD_LIKE, Fit.PICKAXE, Fit.AXE, Fit.SHOVEL))
                .register();
    }
}

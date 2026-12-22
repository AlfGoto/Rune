package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The five Protection Armor Runes (D16, D18): Protection (Common, all damage), Fire, Blast and Projectile Protection (Uncommon, every armor piece) and
 * Feather Falling (Rare, boots only). They never fit the player. The damage is reduced by
 * {@code gameplay.playerrunes.ProtectionListener}, which reads the total of all worn pieces (clamped to 80%).
 * Numbers: config.yml under {@code runes.<id>}.
 */
@AutoService(RuneModule.class)
public final class ArmorProtectionRunesModule implements RuneModule {

    private static final Set<Fit> ANY_PIECE = Set.of(Fit.HELMET, Fit.CHESTPLATE, Fit.LEGGINGS, Fit.BOOTS);

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, PlayerRunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        register(ctx, PlayerRuneIds.PROTECTION, Rarity.COMMON, ANY_PIECE);
        register(ctx, PlayerRuneIds.FIRE_PROTECTION, Rarity.UNCOMMON, ANY_PIECE);
        register(ctx, PlayerRuneIds.BLAST_PROTECTION, Rarity.UNCOMMON, ANY_PIECE);
        register(ctx, PlayerRuneIds.PROJECTILE_PROTECTION, Rarity.UNCOMMON, ANY_PIECE);
        register(ctx, PlayerRuneIds.FEATHER_FALLING, Rarity.RARE, Set.of(Fit.BOOTS));
    }

    private static void register(RuneContext ctx, String id, Rarity rarity, Set<Fit> fits) {
        RuneSpec spec = RuneSpec.configured(ctx, id).rarity(rarity).fits(fits);
        if (id.equals(PlayerRuneIds.FEATHER_FALLING)) {
            spec.job(AgilityJobModule.AGILITY); // a movement Rune (docs/jobs/agility.md)
        }
        spec.register();
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.AgilityJobModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.playerrunes.AegisRune;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The general Player Runes of docs/player-runes.md: Vitality, Aegis, Swiftness,
 * Double Jump, Growth and Shrink.
 * They fit the player only ({@link Fit#PLAYER}), so Rune Armor never takes them. Numbers
 * (base, per-rank, max-rank) are in config.yml under {@code runes.<id>}; the effects run in
 * {@code gameplay.playerrunes}. Swiftness and Double Jump are Agility Runes. The others have no Job, so Rune
 * Caches can give them with the other general passive Runes.
 */
@AutoService(RuneModule.class)
public final class CorePlayerRunesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, PlayerRunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        register(ctx, PlayerRuneIds.VITALITY, Rarity.RARE);
        register(ctx, PlayerRuneIds.AEGIS, Rarity.RARE);
        register(ctx, PlayerRuneIds.SWIFTNESS, Rarity.UNCOMMON);
        register(ctx, PlayerRuneIds.DOUBLE_JUMP, Rarity.EPIC);
        register(ctx, PlayerRuneIds.GROWTH, Rarity.COMMON);
        register(ctx, PlayerRuneIds.SHRINK, Rarity.COMMON);
    }

    private static void register(RuneContext ctx, String id, Rarity rarity) {
        // The effect itself is applied by gameplay.playerrunes. Model = the Rune id (textures from
        // tools/texture-gen/v3/runes.py, docs/art-direction.md).
        var config = ctx.config();
        var spec = RuneSpec.configured(ctx, id).rarity(rarity).fits(Set.of(Fit.PLAYER));
        if (id.equals(PlayerRuneIds.DOUBLE_JUMP)) {
            spec.maxRankOptional(); // +1 jump per Rank (docs/jobs/agility.md, "Scaling")
        }
        if (id.equals(PlayerRuneIds.SWIFTNESS) || id.equals(PlayerRuneIds.DOUBLE_JUMP)) {
            spec.job(AgilityJobModule.AGILITY);
        }
        spec.register().ifPresent(rune -> {
            double base = config.runeNumber(id, "base").orElseThrow();
            double perRank = config.runeNumber(id, "per-rank").orElseThrow();
            if (id.equals(PlayerRuneIds.VITALITY)) {
                // The description shows hearts: the value is in HP (2 HP = 1 heart).
                int max = rune.maxRank().orElseThrow();
                rune.withDescriptionValue("hearts", RankValues.of(base / 2, perRank / 2, max));
            }
            if (id.equals(PlayerRuneIds.AEGIS)) {
                // The description shows the max in hearts (value in HP) and the seconds between two refills.
                int max = rune.maxRank().orElseThrow();
                rune.withDescriptionValue("hearts", RankValues.of(base / 2, perRank / 2, max));
                AegisRune.Settings.from(config)
                        .ifPresent(settings -> rune.withDescriptionValue("delay", rank -> settings.delaySeconds(rank)));
            }
        });
    }
}

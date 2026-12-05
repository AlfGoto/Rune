package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.playerrunes.AegisRune;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRuneIds;
import com.alfgoto.rune.gameplay.playerrunes.PlayerRunesModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.OptionalDouble;
import java.util.Set;
import org.bukkit.Material;

/**
 * The general Player Runes of docs/player-runes.md: Vitality, Aegis, the four Resistances, Swiftness, Double Jump, Growth and Shrink.
 * They fit the player only ({@link Fit#PLAYER}), so Rune Armor never takes them. Numbers
 * (base, per-rank, max-rank) are in config.yml under {@code runes.<id>}; the effects run in
 * {@code gameplay.playerrunes}. They have no Job, so Rune Caches can give them with the other general passive
 * Runes.
 */
@AutoService(RuneModule.class)
public final class CorePlayerRunesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, PlayerRunesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneRegistry runes = ctx.get(RuneRegistry.class);
        EffectRegistry effects = ctx.get(EffectRegistry.class);
        register(ctx, runes, effects, PlayerRuneIds.VITALITY, Rarity.RARE);
        register(ctx, runes, effects, PlayerRuneIds.AEGIS, Rarity.RARE);
        register(ctx, runes, effects, PlayerRuneIds.RESISTANCE_FIRE, Rarity.UNCOMMON);
        register(ctx, runes, effects, PlayerRuneIds.RESISTANCE_BLAST, Rarity.UNCOMMON);
        register(ctx, runes, effects, PlayerRuneIds.RESISTANCE_PROJECTILE, Rarity.UNCOMMON);
        register(ctx, runes, effects, PlayerRuneIds.RESISTANCE_FALL, Rarity.UNCOMMON);
        // Swiftness and Double Jump are Agility Runes (Agility = the future 13th Job, issue #296). They are general
        // Runes (no Job) until the Agility Job exists, and will move there then.
        register(ctx, runes, effects, PlayerRuneIds.SWIFTNESS, Rarity.UNCOMMON);
        register(ctx, runes, effects, PlayerRuneIds.DOUBLE_JUMP, Rarity.EPIC); // Agility Rune too, see above
        register(ctx, runes, effects, PlayerRuneIds.GROWTH, Rarity.COMMON);
        register(ctx, runes, effects, PlayerRuneIds.SHRINK, Rarity.COMMON);
    }

    /** Growth and Shrink have no texture yet: they use the test model (assets/rune/items/test_rune.json). */
    private static String model(String id) {
        return id.equals(PlayerRuneIds.GROWTH) || id.equals(PlayerRuneIds.SHRINK) ? "test_rune" : id;
    }

    private static void register(RuneContext ctx, RuneRegistry runes, EffectRegistry effects, String id, Rarity rarity) {
        var config = ctx.config();
        OptionalDouble base = config.runeNumber(id, "base");
        OptionalDouble perRank = config.runeNumber(id, "per-rank");
        OptionalDouble maxRank = config.runeNumber(id, "max-rank");
        if (base.isEmpty() || perRank.isEmpty() || maxRank.isEmpty()) {
            ctx.logger()
                    .severe("Config 'runes." + id + "' needs base, per-rank and max-rank numbers. Rune '" + id
                            + "' is not registered.");
            return;
        }
        int max = (int) Math.max(1, maxRank.getAsDouble());
        // The effect itself is applied by gameplay.playerrunes, so the Effect does nothing.
        Effect<RuneBlockBreakEvent> effect =
                effects.register(Effect.builder(id, EffectTriggers.BLOCK_BREAK).does(context -> {}));
        Rune rune = new Rune(
                // Model = the Rune id (textures from tools/texture-gen/v3/runes.py, docs/art-direction.md).
                new RuneItem(id, rarity, Material.PAPER, model(id)),
                effect.with(base.getAsDouble(), perRank.getAsDouble(), max),
                Set.of(Fit.PLAYER));
        if (id.equals(PlayerRuneIds.VITALITY)) {
            // The description shows hearts: the value is in HP (2 HP = 1 heart).
            rune.withDescriptionValue("hearts", RankValues.of(base.getAsDouble() / 2, perRank.getAsDouble() / 2, max));
        }
        if (id.equals(PlayerRuneIds.AEGIS)) {
            // The description shows the max in hearts (value in HP) and the seconds between two refills.
            rune.withDescriptionValue("hearts", RankValues.of(base.getAsDouble() / 2, perRank.getAsDouble() / 2, max));
            AegisRune.Settings.from(config)
                    .ifPresent(settings -> rune.withDescriptionValue("delay", rank -> settings.delaySeconds(rank)));
        }
        runes.register(rune);
    }
}

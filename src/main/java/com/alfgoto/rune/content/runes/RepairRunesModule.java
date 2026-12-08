package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.durability.RepairRunes;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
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
        var config = ctx.config();
        var base = config.runeNumber(id, "base");
        var perRank = config.runeNumber(id, "per-rank");
        var maxRank = config.runeNumber(id, "max-rank");
        var seconds = config.runeNumber(id, "seconds");
        if (base.isEmpty() || perRank.isEmpty() || maxRank.isEmpty() || (needsSeconds && seconds.isEmpty())) {
            ctx.logger().severe("Config 'runes." + id + "' is incomplete. Rune '" + id + "' is not registered.");
            return;
        }
        // The repair is done by RepairRunes; this Effect only names the value.
        Effect<RuneBlockBreakEvent> effect = ctx.get(EffectRegistry.class)
                .register(Effect.builder(id, EffectTriggers.BLOCK_BREAK).does(context -> {}));
        // No logo yet: the model is the plain Rarity plate with the Rank, until Alfred makes the logo.
        Rune rune = new Rune(
                new RuneItem(id, rarity, Material.PAPER, id),
                effect.with(base.getAsDouble(), perRank.getAsDouble(), (int) Math.max(1, maxRank.getAsDouble())),
                GEAR);
        if (needsSeconds) {
            rune.withDescriptionValue("seconds", RankValues.of(seconds.getAsDouble(), 0));
        }
        ctx.get(RuneRegistry.class).register(rune);
    }
}

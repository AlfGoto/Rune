package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.gameplay.woodcutting.Boomerang;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.block.Block;

/**
 * Boomerang (docs/jobs/woodcutting.md), an Active Rune, Epic, axe only. The value is the range in blocks (config
 * {@code runes.boomerang}). The click breaks the first log on the look line as a normal tool break, so Treefeller
 * on the same axe fells the tree; the axe is shown flying out and back. No log in range: nothing happens and no
 * cooldown, but the axe cannot be thrown again until it is back in the hand.
 */
@AutoService(RuneModule.class)
public final class BoomerangModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, TriggersModule.class, BlockTrackingModule.class, BlockBreakerModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        String id = Boomerang.BOOMERANG;
        // No cooldown: the axe is thrown again once it is back in the hand, so the effect is built lazily.
        RuneSpec.configured(ctx, id)
                .rarity(Rarity.EPIC)
                .fits(Set.of(Fit.AXE))
                .cooldown(RankValues.of(0, 0))
                .active(() -> effect(ctx, id))
                .register();
    }

    private static Effect<RuneClickEvent> effect(RuneContext ctx, String id) {
        // `when` finds the log (same click), `does` breaks it.
        BlockTracker tracker = ctx.get(BlockTracker.class);
        BlockBreaker breaker = ctx.get(BlockBreaker.class);
        Map<UUID, Block> found = new HashMap<>();
        // One flight per player at a time.
        Set<UUID> flying = new HashSet<>();
        return Effect.builder(id, EffectTriggers.CLICK)
                        .when(context -> {
                            found.remove(context.player().getUniqueId());
                            if (flying.contains(context.player().getUniqueId())) {
                                return false;
                            }
                            var log = Boomerang.firstLog(context.player(), context.value(), tracker);
                            log.ifPresent(block -> found.put(context.player().getUniqueId(), block));
                            return log.isPresent();
                        })
                        .does(context -> {
                            Block log = found.remove(context.player().getUniqueId());
                            if (log != null) {
                                UUID player = context.player().getUniqueId();
                                flying.add(player);
                                Boomerang.fly(
                                        ctx.plugin(),
                                        context.player(),
                                        context.event().item(),
                                        log,
                                        () -> flying.remove(player));
                                // A normal tool break: Treefeller on this axe fells the tree.
                                // (harvest check: a log the axe cannot harvest is never broken)
                                breaker.breakAll(context.player(), List.of(log), BlockBreaker.Options.TOOL);
                            }
                        });
    }
}

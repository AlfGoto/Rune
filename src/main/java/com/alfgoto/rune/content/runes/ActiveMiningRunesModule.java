package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.area.Dash;
import com.alfgoto.rune.gameplay.blast.BlastCharges;
import com.alfgoto.rune.gameplay.detection.VisibleOre;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * The Active pickaxe Runes of docs/jobs/mining.md: Ore Dash, Blast Mine and Great Blast. All numbers come from
 * config {@code runes.<id>}. The blasts themselves are done by {@link BlastListener}.
 */
@AutoService(RuneModule.class)
public final class ActiveMiningRunesModule implements RuneModule {

    private static final String ORE_DASH = "ore_dash";

    private static final Set<Fit> PICKAXE = Set.of(Fit.PICKAXE);

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ActiveEffectsModule.class, ItemsModule.class, EffectsModule.class, TriggersModule.class, BlockBreakerModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        BlastCharges charges = new BlastCharges();
        oreDash(ctx);
        blast(ctx, charges, BlastListener.BLAST_MINE, Rarity.EPIC);
        blast(ctx, charges, BlastListener.GREAT_BLAST, Rarity.LEGENDARY);
        ctx.listen(new BlastListener(
                ctx.get(ItemRegistry.class),
                ctx.get(ActiveEffects.class),
                charges,
                ctx.get(BlockBreaker.class),
                ctx.get(BrokenToolListener.class)::isBroken));
    }

    /**
     * Ore Dash: the value is the range in blocks. The click pushes the player to the ore they look at, if it is
     * in range. Not looking at an ore in range: a message and no cooldown.
     */
    private static void oreDash(RuneContext ctx) {
        var config = ctx.config();
        RuneSpec.configured(ctx, ORE_DASH)
                .rarity(Rarity.RARE)
                .fits(PICKAXE)
                .require("speed-per-block", "max-speed", "lift")
                .active(() -> {
                    double speedPerBlock = config.runeNumber(ORE_DASH, "speed-per-block").getAsDouble();
                    double maxSpeed = config.runeNumber(ORE_DASH, "max-speed").getAsDouble();
                    double lift = config.runeNumber(ORE_DASH, "lift").getAsDouble();
                    // `when` finds the ore the player looks at, `does` (same click) uses it.
                    Map<UUID, Block> found = new HashMap<>();
                    return Effect.builder(ORE_DASH, EffectTriggers.CLICK)
                            .when(context -> {
                                Player player = context.player();
                                found.remove(player.getUniqueId());
                                var ore = VisibleOre.lookedAt(player, context.value());
                                if (ore.isEmpty()) {
                                    player.sendActionBar(Component.translatable(
                                                    "rune.feedback.ore_dash_none",
                                                    "Look at an ore within %s blocks",
                                                    Component.text((int) context.value()))
                                            .color(NamedTextColor.RED));
                                    return false;
                                }
                                found.put(player.getUniqueId(), ore.get());
                                return true;
                            })
                            .does(context -> {
                                Block ore = found.remove(context.player().getUniqueId());
                                if (ore != null) {
                                    // The push is the one of Tree Dash: it works on any block.
                                    Dash.dash(context.player(), ore, speedPerBlock, maxSpeed, lift);
                                }
                            });
                })
                .register();
    }

    /**
     * Blast Mine and Great Blast: the click opens a window of {@code armed-seconds}; every pickaxe block mined
     * with the tool during the window sets it off ({@link BlastListener}). The value is the Rank. The cooldown starts at the click and
     * shrinks each Rank: {@code cooldown} + {@code cooldown-per-rank} per Rank above 1.
     */
    private static void blast(RuneContext ctx, BlastCharges charges, String id, Rarity rarity) {
        var config = ctx.config();
        RuneSpec.configured(ctx, id)
                .valueIsRank(Integer.MAX_VALUE)
                .rarity(rarity)
                .fits(PICKAXE)
                .require("armed-seconds", "cooldown-per-rank")
                .describe("seconds", rank -> config.runeNumber(id, "armed-seconds").getAsDouble())
                .active(() -> Effect.builder(id, EffectTriggers.CLICK)
                        .does(context -> charges.arm(
                                context.player().getUniqueId(),
                                id,
                                config.runeNumber(id, "armed-seconds").getAsDouble())))
                .register();
    }
}

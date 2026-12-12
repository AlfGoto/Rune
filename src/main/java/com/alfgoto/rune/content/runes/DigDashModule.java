package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.area.Dash;
import com.alfgoto.rune.gameplay.detection.VisibleShovelBlock;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RunesModule;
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
 * Dig Dash / Bond fouisseur (docs/jobs/excavation.md): Rare Active shovel Rune. The value is the range in blocks.
 * The click pushes the player to the shovel block they look at, like Ore Dash. No shovel block in range: a message
 * and no cooldown. Numbers: config {@code runes.dig_dash}.
 */
@AutoService(RuneModule.class)
public final class DigDashModule implements RuneModule {

    private static final String ID = "dig_dash";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ItemsModule.class, EffectsModule.class, TriggersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.SHOVEL))
                .job(CoreJobs.EXCAVATION)
                .require("speed-per-block", "max-speed", "lift")
                .active(() -> effect(ctx))
                .register();
    }

    private static Effect<RuneClickEvent> effect(RuneContext ctx) {
        var config = ctx.config();
        var speedPerBlock = config.runeNumber(ID, "speed-per-block");
        var maxSpeed = config.runeNumber(ID, "max-speed");
        var lift = config.runeNumber(ID, "lift");
        // `when` finds the block the player looks at, `does` (same click) uses it.
        Map<UUID, Block> found = new HashMap<>();
        return Effect.builder(ID, EffectTriggers.CLICK)
                        .when(context -> {
                            Player player = context.player();
                            found.remove(player.getUniqueId());
                            var block = VisibleShovelBlock.lookedAt(player, context.value());
                            if (block.isEmpty()) {
                                player.sendActionBar(Component.translatable(
                                                "rune.feedback.dig_dash_none",
                                                "Look at a block to dig within %s blocks",
                                                Component.text((int) context.value()))
                                        .color(NamedTextColor.RED));
                                return false;
                            }
                            found.put(player.getUniqueId(), block.get());
                            return true;
                        })
                        .does(context -> {
                            Block block = found.remove(context.player().getUniqueId());
                            if (block != null) {
                                Dash.dash(
                                        context.player(),
                                        block,
                                        speedPerBlock.getAsDouble(),
                                        maxSpeed.getAsDouble(),
                                        lift.getAsDouble());
                            }
                        });
    }
}

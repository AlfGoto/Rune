package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * Harvest Wave / Vague de moisson (docs/jobs/farming.md): a Legendary Active hoe Rune. The click harvests every mature
 * crop within the radius, through {@link AreaHarvest} (full XP, Cache roll, Mastery, tool wear, Replant combo). The
 * Effect value is the radius. A click with nothing to harvest costs no cooldown. Numbers: config
 * {@code runes.harvest_wave}.
 */
@AutoService(RuneModule.class)
public final class HarvestWaveModule implements RuneModule {

    private static final String ID = "harvest_wave";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, ItemsModule.class, EffectsModule.class, TriggersModule.class, BlockBreakerModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneSpec.configured(ctx, ID)
                .rarity(Rarity.LEGENDARY)
                .fits(Set.of(Fit.HOE))
                .require("height", "max-blocks", "cooldown-per-rank")
                .active(() -> effect(ctx))
                .register();
    }

    private static Effect<RuneClickEvent> effect(RuneContext ctx) {
        var height = ctx.config().runeNumber(ID, "height");
        var maxBlocks = ctx.config().runeNumber(ID, "max-blocks");
        ItemRegistry items = ctx.get(ItemRegistry.class);
        BrokenToolListener broken = ctx.get(BrokenToolListener.class);
        AreaHarvest area = new AreaHarvest(ctx.get(BlockBreaker.class));
        int scanHeight = (int) height.getAsDouble();
        int scanMax = (int) maxBlocks.getAsDouble();
        return Effect.builder(ID, EffectTriggers.CLICK)
                        .when(context -> {
                            Player player = context.player();
                            int radius = (int) context.value();
                            if (scan(player.getLocation().getBlock(), radius, scanHeight, scanMax)
                                    .isEmpty()) {
                                player.sendActionBar(Component.translatable(
                                                "rune.feedback.harvest_wave_none",
                                                "No mature crop within %s blocks",
                                                Component.text(radius))
                                        .color(NamedTextColor.RED));
                                return false;
                            }
                            return true;
                        })
                        .does(context -> {
                            Player player = context.player();
                            var at = player.getLocation();
                            area.harvest(
                                    player,
                                    scan(at.getBlock(), (int) context.value(), scanHeight, scanMax),
                                    tool -> items.of(tool).isPresent() && !broken.isBroken(tool));
                            EffectUsedEvent.fire(player, ID, at, List.of(), context.value());
                        });
    }

    /** The mature crops in a disc of {@code radius} around {@code centre}, {@code height} blocks up and down. */
    public static List<Block> scan(Block centre, int radius, int height, int maxBlocks) {
        List<Block> crops = new ArrayList<>();
        for (Shapes.Offset offset : Shapes.cylinder(radius, height, Shapes.NO_CAP)) {
            Block block = offset.of(centre);
            if (AreaHarvest.isMature(block)) {
                crops.add(block);
                if (crops.size() >= maxBlocks) {
                    return crops;
                }
            }
        }
        return crops;
    }
}

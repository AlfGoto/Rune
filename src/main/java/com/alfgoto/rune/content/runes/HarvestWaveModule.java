package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.MultiBreak;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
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
        return Set.of(RunesModule.class, ItemsModule.class, EffectsModule.class, TriggersModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var base = config.runeNumber(ID, "base");
        var perRank = config.runeNumber(ID, "per-rank");
        var maxRank = config.runeNumber(ID, "max-rank");
        var cooldown = config.runeNumber(ID, "cooldown");
        var cooldownPerRank = config.runeNumber(ID, "cooldown-per-rank");
        var height = config.runeNumber(ID, "height");
        var maxBlocks = config.runeNumber(ID, "max-blocks");
        if (base.isEmpty()
                || perRank.isEmpty()
                || maxRank.isEmpty()
                || cooldown.isEmpty()
                || cooldownPerRank.isEmpty()
                || height.isEmpty()
                || maxBlocks.isEmpty()) {
            ctx.logger().severe("Config 'runes." + ID + "' needs base, per-rank, max-rank, cooldown,"
                    + " cooldown-per-rank, height and max-blocks numbers. Rune '" + ID + "' is not registered.");
            return;
        }
        ItemRegistry items = ctx.get(ItemRegistry.class);
        BrokenToolListener broken = ctx.get(BrokenToolListener.class);
        AreaHarvest area = new AreaHarvest(new MultiBreak(ctx.get(Triggers.class)));
        int scanHeight = (int) height.getAsDouble();
        int scanMax = (int) maxBlocks.getAsDouble();
        Effect<RuneClickEvent> effect = ctx.get(EffectRegistry.class)
                .register(Effect.builder(ID, EffectTriggers.CLICK)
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
                            player.getWorld().playSound(at, Sound.ITEM_CROP_PLANT, 1f, 0.8f);
                            player.getWorld()
                                    .spawnParticle(Particle.SWEEP_ATTACK, at.clone().add(0, 0.5, 0), 12, 3, 0.2, 3, 0);
                        }));
        int max = (int) Math.max(1, maxRank.getAsDouble());
        ctx.get(RuneRegistry.class)
                .register(Rune.active(
                        new RuneItem(ID, Rarity.LEGENDARY, Material.PAPER, ID),
                        effect.with(base.getAsDouble(), perRank.getAsDouble(), max),
                        Set.of(Fit.HOE),
                        null,
                        RankValues.of(cooldown.getAsDouble(), cooldownPerRank.getAsDouble(), max)));
    }

    /** The mature crops in a disc of {@code radius} around {@code centre}, {@code height} blocks up and down. */
    public static List<Block> scan(Block centre, int radius, int height, int maxBlocks) {
        List<Block> crops = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radius * radius) {
                    continue;
                }
                for (int dy = -height; dy <= height; dy++) {
                    Block block = centre.getRelative(dx, dy, dz);
                    if (AreaHarvest.isMature(block)) {
                        crops.add(block);
                        if (crops.size() >= maxBlocks) {
                            return crops;
                        }
                    }
                }
            }
        }
        return crops;
    }
}

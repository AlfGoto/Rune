package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.config.SpeedRuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * Specialist: &lt;block&gt; for shovels (docs/jobs/excavation.md): dirt, sand, gravel, clay and snow. Same speed
 * numbers as Specialist: &lt;ore&gt; (config {@code runes.speed.specialist}); SpeedListener applies the speed.
 */
@AutoService(RuneModule.class)
public final class ExcavationRunesModule implements RuneModule {

    /** The blocks of Specialist: &lt;block&gt; (id, matching blocks). */
    static final Map<String, Set<Material>> BLOCKS = blocks();

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, SpeedModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneRegistry runes = ctx.get(RuneRegistry.class);
        EffectRegistry effects = ctx.get(EffectRegistry.class);
        SpeedBonuses speed = ctx.get(SpeedBonuses.class);
        SpeedRuneConfig config = ctx.config().speedRunes();

        for (Map.Entry<String, Set<Material>> block : BLOCKS.entrySet()) {
            String id = "specialist_" + block.getKey();
            speed.register(id, (player, broken) -> block.getValue().contains(broken.getType()));
            // The speed is applied by SpeedListener, so the Effect itself does nothing.
            Effect<RuneBlockBreakEvent> effect =
                    effects.register(Effect.builder(id, EffectTriggers.BLOCK_BREAK).does(context -> {}));
            // Model: assets/rune/items/<id>.json, layered with the Rank (docs/art-direction.md, "Runes").
            runes.register(new Rune(
                            new RuneItem(id, Rarity.COMMON, Material.PAPER, id),
                            effect.with(
                                    config.specialistPerRank(),
                                    config.specialistPerRank(),
                                    config.specialistMaxRank()),
                            Set.of(Fit.SHOVEL),
                            CoreJobs.EXCAVATION)
                    .withDescriptionTemplate("specialist_block", "rune.target.block." + block.getKey()));
        }
    }

    private static Map<String, Set<Material>> blocks() {
        Map<String, Set<Material>> blocks = new LinkedHashMap<>();
        blocks.put(
                "dirt",
                Set.of(
                        Material.DIRT,
                        Material.GRASS_BLOCK,
                        Material.COARSE_DIRT,
                        Material.PODZOL,
                        Material.ROOTED_DIRT,
                        Material.MYCELIUM));
        blocks.put("sand", Set.of(Material.SAND, Material.RED_SAND));
        blocks.put("gravel", Set.of(Material.GRAVEL));
        blocks.put("clay", Set.of(Material.CLAY));
        blocks.put("snow", Set.of(Material.SNOW, Material.SNOW_BLOCK));
        return blocks;
    }
}

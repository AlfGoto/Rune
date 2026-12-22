package com.alfgoto.rune.content.items;

import com.alfgoto.rune.content.jobs.FishingJobModule;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.fishing.BiteSpeed;
import com.alfgoto.rune.gameplay.fishing.BiteSpeedModule;
import com.alfgoto.rune.gameplay.fishing.FishedRelic;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.FishingLootModule;
import com.alfgoto.rune.gameplay.fishing.FishingSpots;
import com.alfgoto.rune.gameplay.fishing.FishingSpotsModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RelicParticle;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import org.bukkit.Particle;
import org.bukkit.configuration.file.FileConfiguration;

/**
 * Leviathan, the Fishing Relic, and its Golden Spot (docs/jobs/fishing/leviathan.md). No recipe: it is only fished up,
 * in any Fishing Spot, from a Fishing Level. Numbers: {@code config/leviathan.yml}.
 */
@AutoService(RuneModule.class)
public final class LeviathanModule implements RuneModule {

    static final String ID = "leviathan";

    /** Drips of water and a rare gold spark. */
    private static final RelicParticle[] PARTICLES = {
        RelicParticle.of(Particle.DRIPPING_WATER, 3), RelicParticle.rare(Particle.WAX_ON, 2, 0.3)
    };

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                ActiveEffectsModule.class,
                JobsModule.class,
                FishingJobModule.class,
                FishingSpotsModule.class,
                FishingLootModule.class,
                BiteSpeedModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        FishingSpots spots = ctx.get(FishingSpots.class);
        FishingLoot loot = ctx.get(FishingLoot.class);

        double chance = config.traitNumber(ID, "chance_percent");
        int seconds = (int) config.traitNumber(ID, "golden_seconds");
        double luck = config.traitNumber(ID, "golden_luck_percent");
        FileConfiguration file = ctx.plugin().getConfig();
        double speed = file.getDouble("fishing.golden-spot.bite-speed");
        Map<FishingLoot.Kind, Double> kinds = goldenKinds(file);
        items.register(RuneItem.tool(ID, Rarity.LEGENDARY, ToolKind.FISHING_ROD, ID,
                ToolSpec.DEFAULT.withTrait(ID, 0, TraitBinding.always(LeviathanListener.EFFECT_ID, chance))
                        .described("chance", chance)
                        .described("seconds", seconds)
                        .described("speed", speed)
                        .withParticles(PARTICLES)));

        // Alone in its kind: the weight of the entry changes nothing, the odds are those of the kind.
        loot.add(
                FishingLoot.Kind.RELICS,
                new FishedRelic(ID, FishingJobModule.FISHING, (int) config.traitNumber(ID, "min_level"),
                        ctx.get(JobProgress.class), items),
                1,
                Rarity.LEGENDARY);
        loot.addSpotLuckBonus(bobber -> spots.isGolden(bobber) ? luck / 100 : 0);
        loot.addSpotKindFactor((bobber, kind) -> spots.isGolden(bobber) ? kinds.getOrDefault(kind, 1.0) : 1);
        ctx.get(BiteSpeed.class).add(bobber -> spots.isGolden(bobber) ? speed : 1);
        ctx.listen(new LeviathanListener(
                ctx.get(ActiveEffects.class), spots, seconds, RandomGenerator.getDefault()));
    }

    /** How much each kind of catch is multiplied by in a Golden Spot. A kind not listed does not change. */
    private static Map<FishingLoot.Kind, Double> goldenKinds(FileConfiguration file) {
        Map<FishingLoot.Kind, Double> factors = new EnumMap<>(FishingLoot.Kind.class);
        for (FishingLoot.Kind kind : FishingLoot.Kind.values()) {
            String path = "fishing.golden-spot.kinds." + kind.id();
            if (file.contains(path)) {
                factors.put(kind, file.getDouble(path));
            }
        }
        return factors;
    }
}

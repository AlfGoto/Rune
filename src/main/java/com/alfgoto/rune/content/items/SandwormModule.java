package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.drops.DropPipeline;
import com.alfgoto.rune.gameplay.drops.DropsModule;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Echoes;
import com.alfgoto.rune.gameplay.runes.EchoesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Sandworm (docs/jobs/excavation.md): Legendary, diamond tier shovel, no recipe (found in loot only, see config
 * {@code structure-loot}). This module registers the item and starts its tunnel ({@link SandwormListener}). Numbers:
 * config {@code traits.sandworm}.
 */
@AutoService(RuneModule.class)
public final class SandwormModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, ActiveEffectsModule.class, TriggersModule.class, BlockBreakerModule.class, DropsModule.class, EchoesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        int length = (int) config.traitNumber("sandworm", "length");
        double cooldown = config.traitNumber("sandworm", "cooldown_seconds");
        int riftLength = (int) config.traitNumber("rift", "length");
        double riftCooldown = config.traitNumber("rift", "cooldown_seconds");
        double radius = config.traitNumber("tidecarver", "radius");
        items.register(RuneItem.tool("sandworm", Rarity.LEGENDARY, ToolKind.SHOVEL, "sandworm",
                ToolSpec.DEFAULT.withTrait("sandworm", 0,
                        TraitBinding.always(SandwormListener.EFFECT_ID, 1) /* on/off flag */)
                        .described("length", length)
                        .described("cooldown", cooldown)
                        .withParticles(RelicLooks.SANDWORM)));
        // Rift (Fused Relic): the Tidecarver sphere and speed (same effect ids) + the Sandworm tunnel, 5x5 and longer.
        items.register(RuneItem.tool("rift", Rarity.LEGENDARY, ToolKind.SHOVEL, "rift",
                ToolSpec.DEFAULT.withTrait("rift", 0,
                        TraitBinding.always(SandwormListener.RIFT_ID, 1) /* on/off flag */,
                        TraitBinding.always(SphereDigListener.EFFECT_ID, radius),
                        TraitBinding.always(HeldTraits.NO_WATER_PENALTY, 1))
                        .described("radius", radius)
                        .described("length", riftLength)
                        .described("cooldown", riftCooldown)
                        .withParticles(RelicLooks.RIFT)));
        SandwormListener sandworm = new SandwormListener(
                items,
                ctx.get(ActiveEffects.class),
                ctx.get(CooldownService.class),
                ctx.get(BlockBreaker.class),
                ctx.get(DropPipeline.class),
                ctx.get(BrokenToolListener.class)::isBroken,
                length,
                cooldown,
                riftLength,
                riftCooldown,
                ctx.get(Echoes.class));
        ctx.listen(sandworm);
        ctx.get(Triggers.class).addClickUse(sandworm::hasTunnel);
    }
}

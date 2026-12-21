package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.traits.TraitsModule;
import com.alfgoto.rune.gameplay.weapons.WeaponsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Archery Relics (docs/jobs/combat-archery.md): Phoenix Bow (a fire burst where its arrows land) and Ghast Wand
 * (a laser of range 100, every 3rd shot also a ghast fireball). Legendary, no recipe: they come from structure chests
 * and Legendary Archery Quests (config {@code structure-loot}). The wand is a normal wand, so {@code WandListener}
 * fires its laser; {@link GhastFireballListener} adds the fireball. Numbers: config {@code traits.phoenix_bow} and
 * {@code traits.ghast_wand}.
 */
@AutoService(RuneModule.class)
public final class ArcheryRelicsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                ItemsModule.class,
                TraitsModule.class,
                ActiveEffectsModule.class,
                WeaponsModule.class,
                WandsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        RuneConfig config = ctx.config();
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ActiveEffects effects = ctx.get(ActiveEffects.class);

        double radius = config.traitNumber("phoenix_bow", "radius");
        double seconds = config.traitNumber("phoenix_bow", "burn_seconds");
        // The Phoenix Bow texture is not drawn yet: it uses the Hunter's Bow model as a placeholder.
        items.register(RuneItem.tool("phoenix_bow", Rarity.LEGENDARY, ToolKind.BOW, "hunters_bow",
                ToolSpec.DEFAULT.withTrait("phoenix_bow", 0, TraitBinding.always(PhoenixBurstListener.EFFECT_ID, 1))
                        .described("radius", radius)
                        .described("seconds", seconds)
                        .withParticles(RelicLooks.PHOENIX_BOW)));
        ctx.listen(new PhoenixBurstListener(ctx.plugin(), effects, radius, (int) Math.round(seconds * 20),
                (int) config.traitNumber("phoenix_bow", "ring_count"),
                (int) config.traitNumber("phoenix_bow", "ring_interval_ticks"),
                (int) config.traitNumber("phoenix_bow", "ember_interval_ticks")));

        double range = config.traitNumber("ghast_wand", "range");
        int every = (int) config.traitNumber("ghast_wand", "shots_per_fireball");
        float power = (float) config.traitNumber("ghast_wand", "fireball_power");
        items.register(RuneItem.tool("ghast_wand", Rarity.LEGENDARY, ToolKind.WAND, "ghast_wand",
                ToolSpec.DEFAULT.withTrait("ghast_wand", 0,
                        TraitBinding.always(WandsModule.RANGE_EFFECT, range),
                        TraitBinding.always(GhastFireballListener.EFFECT_ID, every))
                        .described("range", range)
                        .described("shots", every)
                        .withParticles(RelicLooks.GHAST_WAND)));
        ctx.listen(new GhastFireballListener(ctx.plugin(), effects, power));
    }
}

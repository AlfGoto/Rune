package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.Triggers;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.drops.MagnetListener;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.farming.AreaHarvest;
import com.alfgoto.rune.gameplay.items.BrokenToolListener;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Echoes;
import com.alfgoto.rune.gameplay.runes.EchoesModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.gameplay.woodcutting.ReplantRules;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Harvest Moon / Lune des moissons (docs/jobs/farming.md): a Farming Relic hoe. A right-click harvests every
 * mature crop within the radius through {@link AreaHarvest} (full XP, Cache roll, Mastery, tool wear), replants each
 * one (built-in Replant, one seed each from the inventory) and sends the drops to the inventory (built-in Magnet).
 * The Trait value of {@link #EFFECT_ID} is the radius and the value of {@link #COOLDOWN_ID} the cooldown in seconds,
 * so the Fused Relic Eden can reuse both. Found in village chests (config {@code structure-loot}). Numbers: config
 * {@code traits.harvest_moon}.
 */
@AutoService(RuneModule.class)
public final class HarvestMoonModule implements RuneModule {

    public static final String EFFECT_ID = "harvest_moon";
    public static final String COOLDOWN_ID = "harvest_moon_cooldown";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class, RunesModule.class, ActiveEffectsModule.class, TriggersModule.class, BlockTrackingModule.class, BlockBreakerModule.class, EchoesModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        double radius = config.traitNumber("harvest_moon", "radius");
        double cooldown = config.traitNumber("harvest_moon", "cooldown_seconds");
        double magnet = config.traitNumber("harvest_moon", "magnet_radius");
        int height = (int) config.traitNumber("harvest_moon", "height");
        int maxBlocks = (int) config.traitNumber("harvest_moon", "max_blocks");
        ItemRegistry items = ctx.get(ItemRegistry.class);
        items.register(RuneItem.tool("harvest_moon", Rarity.LEGENDARY, ToolKind.HOE, "harvest_moon",
                ToolSpec.DEFAULT.withTrait("harvest_moon", 0,
                        TraitBinding.always(EFFECT_ID, radius),
                        TraitBinding.always(COOLDOWN_ID, cooldown),
                        TraitBinding.always(ReplantRules.REPLANT, 1),
                        TraitBinding.always(MagnetListener.ID, magnet))
                        .described("radius", radius)
                        .described("cooldown", cooldown)
                        .withParticles(RelicLooks.HARVEST_MOON)));
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        BrokenToolListener broken = ctx.get(BrokenToolListener.class);
        // The click must not till the ground, even while the Relic recharges.
        ctx.get(Triggers.class).addClickUse((player, tool) -> items.of(tool).isPresent()
                && !broken.isBroken(tool)
                && Stacking.total(EFFECT_ID, effects.tool(player)) > 0);
        AreaHarvest area = new AreaHarvest(ctx.get(BlockBreaker.class));
        ctx.listen(new HarvestMoonListener(
                items, effects, ctx.get(CooldownService.class), broken::isBroken, area, height, maxBlocks, ctx.get(Echoes.class)));
    }
}

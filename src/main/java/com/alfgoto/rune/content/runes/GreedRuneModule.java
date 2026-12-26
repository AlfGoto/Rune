package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.combat.CombatXpModule;
import com.alfgoto.rune.gameplay.combat.KillWeapon;
import com.alfgoto.rune.gameplay.drops.DropPipeline;
import com.alfgoto.rune.gameplay.drops.DropsModule;
import com.alfgoto.rune.gameplay.durability.DurabilityModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.FishingStatsModule;
import com.alfgoto.rune.gameplay.greed.GreedDrops;
import com.alfgoto.rune.gameplay.greed.GreedKillLoot;
import com.alfgoto.rune.gameplay.greed.GreedRules;
import com.alfgoto.rune.gameplay.greed.GreedWear;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Set;

/**
 * The Greed Rune (Cursed): more of everything, and the item falls apart. Blocks ({@link GreedDrops}), mob loot
 * ({@link GreedKillLoot}), catches of a rod ({@link FishingLoot#addSureExtraCatches}) and the extra wear
 * ({@link GreedWear}). Numbers: config, "runes.greed".
 */
@AutoService(RuneModule.class)
public final class GreedRuneModule implements RuneModule {

    static final String ID = GreedRules.ID;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                ItemsModule.class,
                ActiveEffectsModule.class,
                DropsModule.class,
                DurabilityModule.class,
                CombatXpModule.class,
                FishingStatsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var registered = RuneSpec.configured(ctx, ID)
                .rarity(Rarity.CURSED)
                .fits(Set.of(
                        Fit.PICKAXE, Fit.AXE, Fit.SHOVEL, Fit.HOE, Fit.SWORD_LIKE, Fit.BOW_LIKE, Fit.FISHING_ROD))
                .valueIsRank(3)
                .require("drops", "drops-per-rank", "wear", "wear-per-rank")
                .describe("drops", rank -> rules(ctx).dropFactor(rank))
                .describe("wear", rank -> rules(ctx).wearFactor(rank))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        GreedRules rules = rules(ctx);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ActiveEffects active = ctx.get(ActiveEffects.class);
        ToolLoadout loadout = ctx.get(ToolLoadout.class);
        ctx.get(DropPipeline.class).register(DropPipeline.Stage.MULTIPLY, new GreedDrops(items, active, rules));
        ctx.listen(new GreedKillLoot(ctx.get(KillWeapon.class), loadout, items, rules));
        ctx.listen(new GreedWear(items, loadout, rules));
        ctx.get(FishingLoot.class)
                .addSureExtraCatches(player ->
                        rules.extraCatches((int) Math.round(Stacking.total(ID, active.tool(player)))));
    }

    private static GreedRules rules(RuneContext ctx) {
        var config = ctx.config();
        return new GreedRules(
                config.runeNumber(ID, "drops").orElse(1),
                config.runeNumber(ID, "drops-per-rank").orElse(0),
                config.runeNumber(ID, "wear").orElse(1),
                config.runeNumber(ID, "wear-per-rank").orElse(0),
                config.runeNumber(ID, "catches-per-rank").orElse(1));
    }
}

package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.foundations.triggers.TriggersModule;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.gameplay.woodcutting.Boomerang;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;

/**
 * Boomerang (D20, Q17), an Active Rune, Epic, axe, pickaxe, shovel and sword-like weapon. A sword-like weapon is
 * thrown at mobs instead of blocks (see {@link Boomerang#flyAtMobs}). The value is the range in blocks (config
 * {@code runes.boomerang}, no Max Rank). The click breaks the first block on the look line (natural, and the tool can
 * harvest it) as a normal tool break, so Treefeller on the same axe fells the tree; the tool is shown flying out and
 * back. A placed or unharvestable block stops it. No block to break: nothing happens and no
 * cooldown, but the axe cannot be thrown again until it is back in the hand.
 */
@AutoService(RuneModule.class)
public final class BoomerangModule implements RuneModule {

    /** Cooldown key of a sword throw: one per full-power action. */
    private static final String THROW_KEY = "boomerang_throw";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, TriggersModule.class, BlockTrackingModule.class, BlockBreakerModule.class,
                ActiveEffectsModule.class, ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        String id = Boomerang.BOOMERANG;
        // No cooldown: the axe is thrown again once it is back in the hand, so the effect is built lazily.
        RuneSpec.configured(ctx, id)
                .rarity(Rarity.EPIC)
                .values(RankValues.firstThen(
                        ctx.config().runeNumber(id, "base").getAsDouble(),
                        ctx.config().runeNumber(id, "second").getAsDouble(),
                        ctx.config().runeNumber(id, "per-rank").getAsDouble()))
                .fits(Set.of(Fit.AXE, Fit.PICKAXE, Fit.SHOVEL, Fit.SWORD_LIKE))
                .cooldown(RankValues.of(0, 0))
                .active(() -> effect(ctx, id))
                .register();
    }

    private static Effect<RuneClickEvent> effect(RuneContext ctx, String id) {
        // `when` finds the log (same click), `does` breaks it.
        BlockTracker tracker = ctx.get(BlockTracker.class);
        BlockBreaker breaker = ctx.get(BlockBreaker.class);
        CooldownService cooldowns = ctx.get(CooldownService.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        Map<UUID, Block> found = new HashMap<>();
        // One flight per player at a time.
        Set<UUID> flying = new HashSet<>();
        // Players whose click throws a weapon at mobs, not a tool at a block.
        Set<UUID> atMobs = new HashSet<>();
        return Effect.builder(id, EffectTriggers.CLICK)
                .when(context -> {
                    found.remove(context.player().getUniqueId());
                    atMobs.remove(context.player().getUniqueId());
                    if (flying.contains(context.player().getUniqueId())) {
                        return false;
                    }
                    ItemStack tool = context.event().item();
                    if (!Boomerang.isBlockTool(tool)) {
                        // One throw per full-power action of the weapon (Attack Speed, like melee).
                        if (cooldowns.remaining(context.player().getUniqueId(), THROW_KEY) > 0) {
                            return false;
                        }
                        atMobs.add(context.player().getUniqueId());
                        return true;
                    }
                    // The axe flies through leaves; a placed or unharvestable block stops any tool.
                    var log = Boomerang.firstBlock(
                            context.player(),
                            context.value(),
                            tracker,
                            Tag.ITEMS_AXES.isTagged(tool.getType()),
                            block -> breaker.canHarvest(block, tool));
                    log.ifPresent(block -> found.put(context.player().getUniqueId(), block));
                    return log.isPresent();
                })
                .does(context -> {
                    UUID thrower = context.player().getUniqueId();
                    if (atMobs.remove(thrower)) {
                        flying.add(thrower);
                        double base = items.of(context.event().item())
                                .flatMap(items::toolStats)
                                .map(ToolStats::attackSpeed)
                                .orElse(1.0);
                        double perSecond = AttackSpeed.perSecond(
                                base, Stacking.total(AttackSpeed.EFFECT, effects.tool(context.player())));
                        if (perSecond > 0) {
                            cooldowns.start(context.player(), THROW_KEY, 1 / perSecond);
                        }
                        Boomerang.flyAtMobs(
                                ctx.plugin(),
                                context.player(),
                                context.event().item(),
                                context.value(),
                                () -> flying.remove(thrower));
                        return;
                    }
                    Block log = found.remove(context.player().getUniqueId());
                    if (log != null) {
                        UUID player = context.player().getUniqueId();
                        flying.add(player);
                        Boomerang.fly(
                                ctx.plugin(),
                                context.player(),
                                context.event().item(),
                                log,
                                () -> flying.remove(player));
                        // A normal tool break: Treefeller on this axe fells the tree.
                        // (harvest check: a log the axe cannot harvest is never broken)
                        breaker.breakAll(context.player(), List.of(log), BlockBreaker.Options.TOOL);
                    }
                });
    }
}

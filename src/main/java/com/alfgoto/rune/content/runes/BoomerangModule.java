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
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.ActiveEffectsModule;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.woodcutting.ThrownSwordHooks;
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.gameplay.woodcutting.Boomerang;
import com.alfgoto.rune.gameplay.woodcutting.BoomerangExtras;
import com.alfgoto.rune.gameplay.zap.ZapTargets;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Boomerang (D20, Q17), an Active Rune, Epic, axe, pickaxe, shovel and sword-like weapon. A sword-like weapon is
 * thrown at mobs instead of blocks (see {@link Boomerang#flyAtMobs}). The value is the range in blocks (config
 * {@code runes.boomerang}, no Max Rank). The click breaks the first block on the look line (natural, and the tool can
 * harvest it) as a normal tool break, so Treefeller on the same axe fells the tree; the tool is shown flying out and
 * back. A placed or unharvestable block stops it. No block to break: nothing happens and no
 * cooldown, but the axe cannot be thrown again until it is back in the hand.
 *
 * <p>With Multishot on the same weapon, each throw sends one extra copy per Multishot Rank ({@link BoomerangExtras}):
 * a tool at the blocks around the target, a sword-like weapon at the mobs around it.
 */
@AutoService(RuneModule.class)
public final class BoomerangModule implements RuneModule {

    /** Cooldown key of a sword throw: one per full-power action. */
    private static final String THROW_KEY = "boomerang_throw";

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, TriggersModule.class, BlockTrackingModule.class, BlockBreakerModule.class,
                ActiveEffectsModule.class, ItemsModule.class, SwordCombosModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        String id = Boomerang.BOOMERANG;
        // No cooldown: the axe is thrown again once it is back in the hand, so the effect is built lazily.
        // One flight per player at a time.
        Set<UUID> flying = new HashSet<>();
        RuneSpec.configured(ctx, id)
                .rarity(Rarity.EPIC)
                .values(RankValues.firstThen(
                        ctx.config().runeNumber(id, "base").getAsDouble(),
                        ctx.config().runeNumber(id, "second").getAsDouble(),
                        ctx.config().runeNumber(id, "per-rank").getAsDouble()))
                .fits(Set.of(Fit.AXE, Fit.PICKAXE, Fit.SHOVEL, Fit.SWORD_LIKE))
                .cooldown(RankValues.of(0, 0))
                .require("extra-block-radius", "extra-mob-radius", "extra-spread-degrees")
                // Echo waits until the weapon is back (and a sword may be thrown again).
                .runningWhile(player -> flying.contains(player)
                        || ctx.get(CooldownService.class).remaining(player, THROW_KEY) > 0)
                .active(() -> effect(ctx, id, flying))
                .register();
    }

    private static Effect<RuneClickEvent> effect(RuneContext ctx, String id, Set<UUID> flying) {
        // `when` finds the log (same click), `does` breaks it.
        BlockTracker tracker = ctx.get(BlockTracker.class);
        BlockBreaker breaker = ctx.get(BlockBreaker.class);
        CooldownService cooldowns = ctx.get(CooldownService.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);
        ActiveEffects effects = ctx.get(ActiveEffects.class);
        ThrownSwordHooks hooks = ctx.get(ThrownSwordHooks.class);
        // Multishot's extra throws.
        int blockRadius = (int) ctx.config().runeNumber(id, "extra-block-radius").orElse(0);
        double mobRadius = ctx.config().runeNumber(id, "extra-mob-radius").orElse(0);
        double spread = ctx.config().runeNumber(id, "extra-spread-degrees").orElse(0);
        Map<UUID, Block> found = new HashMap<>();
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
                        double perSecond = items.of(context.event().item())
                                .flatMap(items::toolStats)
                                .map(base -> WeaponStats.of(base, effects.tool(context.player())).attackSpeed())
                                .orElse(1.0);
                        if (perSecond > 0) {
                            cooldowns.start(context.player(), THROW_KEY, 1 / perSecond);
                        }
                        List<BoomerangExtras.Copy<LivingEntity>> copies = mobCopies(
                                context.player(),
                                context.value(),
                                Multishot.extra(effects.tool(context.player())),
                                mobRadius,
                                spread);
                        Runnable back = BoomerangExtras.afterAll(1 + copies.size(), () -> flying.remove(thrower));
                        Boomerang.flyAtMobs(
                                ctx.plugin(), context.player(), context.event().item(), context.value(), hooks, back);
                        copies.forEach(copy -> Boomerang.flyCopy(
                                ctx.plugin(),
                                context.player(),
                                context.event().item(),
                                context.value(),
                                copy,
                                hooks,
                                back));
                        return;
                    }
                    Block log = found.remove(context.player().getUniqueId());
                    if (log != null) {
                        UUID player = context.player().getUniqueId();
                        flying.add(player);
                        ItemStack tool = context.event().item();
                        List<Block> extras = BoomerangExtras.blocksAround(
                                log,
                                Multishot.extra(effects.tool(context.player())),
                                blockRadius,
                                block -> BoomerangExtras.isExtraTarget(
                                        block, tool, tracker, b -> breaker.canHarvest(b, tool)));
                        Runnable back = BoomerangExtras.afterAll(1 + extras.size(), () -> flying.remove(player));
                        Boomerang.fly(ctx.plugin(), context.player(), tool, log, true, back);
                        extras.forEach(
                                extra -> Boomerang.fly(ctx.plugin(), context.player(), tool, extra, false, back));
                        // A normal tool break: Treefeller on this axe fells the tree.
                        // (harvest check: a log the axe cannot harvest is never broken)
                        List<Block> targets = new ArrayList<>();
                        targets.add(log);
                        targets.addAll(extras);
                        breaker.breakAll(context.player(), targets, BlockBreaker.Options.TOOL);
                    }
                });
    }

    /**
     * Multishot on a sword-like weapon: the extra copies go to the hostile mobs the player can see around the mob the
     * weapon is thrown at, nearest first.
     */
    private static List<BoomerangExtras.Copy<LivingEntity>> mobCopies(
            Player player, double range, int extra, double radius, double spread) {
        if (extra <= 0) {
            return List.of();
        }
        List<LivingEntity> around = Boomerang.firstMob(player, range)
                .map(target -> ZapTargets.hostilesNear(target.getLocation(), radius, Integer.MAX_VALUE).stream()
                        .filter(mob -> !mob.equals(target) && player.hasLineOfSight(mob))
                        .toList())
                .orElse(List.of());
        return BoomerangExtras.mobCopies(extra, around, spread);
    }
}

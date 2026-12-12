package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.jobs.BlockXpRules;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.google.auto.service.AutoService;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.inventory.ItemStack;

/**
 * The extra drop of a berry right-click on a hoe (berries are not broken, so the block listeners miss them).
 * {@link BerryListener} rolls the hoe drop bonus. It only gives drops on a Harvest that gave full Job XP.
 */
@AutoService(RuneModule.class)
public final class FarmingRunesModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, SpeedModule.class, BlockTrackingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        SpeedBonuses bonuses = ctx.get(SpeedBonuses.class);

        ctx.listen(new BerryListener(
                bonuses,
                ctx.get(BlockTracker.class),
                // Only checks "< 1"; bone meal is checked by tag.
                new BlockXpRules(1),
                () -> ThreadLocalRandom.current().nextDouble()));
    }

    /**
     * The extra drop of a berry right-click (sweet berries, glow berries). Only a natural Harvest at full growth
     * counts: a young bush, or a bone-meal one, gives nothing extra. Runs before Job XP is paid (MONITOR).
     */
    static final class BerryListener implements Listener {

        private final SpeedBonuses bonuses;
        private final BlockTracker tracker;
        private final BlockXpRules rules;
        private final DoubleSupplier random;

        BerryListener(SpeedBonuses bonuses, BlockTracker tracker, BlockXpRules rules, DoubleSupplier random) {
            this.bonuses = bonuses;
            this.tracker = tracker;
            this.rules = rules;
            this.random = random;
        }

        @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
        public void onHarvest(PlayerHarvestBlockEvent event) {
            Block block = event.getHarvestedBlock();
            if (rules.harvestMultiplier(block.getBlockData(), tracker.tags(block)) < 1
                    || tracker.has(block, BlockTag.GROWN_BONEMEAL)) {
                return;
            }
            double chance = bonuses.hoeDropPercent(
                    event.getPlayer().getInventory().getItemInMainHand(), event.getPlayer(), block);
            int extra = Stacking.rolls(chance, random);
            if (extra <= 0 || event.getItemsHarvested().isEmpty()) {
                return;
            }
            ItemStack more = event.getItemsHarvested().get(0).clone();
            more.setAmount(extra);
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), more);
        }
    }
}

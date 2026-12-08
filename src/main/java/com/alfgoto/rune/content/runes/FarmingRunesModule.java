package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.foundations.blocktracking.BlockTag;
import com.alfgoto.rune.foundations.blocktracking.BlockTracker;
import com.alfgoto.rune.foundations.blocktracking.BlockTrackingModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.foundations.triggers.RuneBlockBreakEvent;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectRegistry;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.BlockXpRules;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.runes.SpeedBonuses;
import com.alfgoto.rune.gameplay.runes.SpeedModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.DoubleSupplier;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerHarvestBlockEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Specialist: &lt;crop&gt; for hoes (docs/jobs/farming.md): +10% chance of +1 drop per Rank on one crop. It is an
 * Affinity-style drop effect: {@code HoeAffinityListener} rolls it for a harvested crop block, and
 * {@link BerryListener} rolls it for a berry right-click (berries are not broken). It only gives drops on a
 * Harvest that gave full Job XP.
 */
@AutoService(RuneModule.class)
public final class FarmingRunesModule implements RuneModule {

    /** The crops of Specialist: &lt;crop&gt; (id, matching blocks). */
    private static final Map<String, Set<Material>> CROPS = crops();

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(RunesModule.class, EffectsModule.class, SpeedModule.class, BlockTrackingModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        OptionalDouble perRank = config.runeNumber("specialist_crop", "per-rank");
        OptionalDouble maxRank = config.runeNumber("specialist_crop", "max-rank");
        if (perRank.isEmpty() || perRank.getAsDouble() <= 0 || maxRank.isEmpty() || maxRank.getAsDouble() < 1) {
            ctx.logger()
                    .severe("Config 'runes.specialist_crop' needs per-rank and max-rank numbers (above 0). "
                            + "The Specialist crop Runes are not registered.");
            return;
        }
        RuneRegistry runes = ctx.get(RuneRegistry.class);
        EffectRegistry effects = ctx.get(EffectRegistry.class);
        SpeedBonuses bonuses = ctx.get(SpeedBonuses.class);

        for (Map.Entry<String, Set<Material>> crop : CROPS.entrySet()) {
            String id = "specialist_" + crop.getKey();
            // On a hoe, an Affinity-style effect gives +1 drop chance and never speed.
            bonuses.registerAffinity(id, (player, block) -> crop.getValue().contains(block.getType()));
            // The drop is rolled by the drop listeners, so the Effect itself does nothing.
            Effect<RuneBlockBreakEvent> effect =
                    effects.register(Effect.builder(id, EffectTriggers.BLOCK_BREAK).does(context -> {}));
            // Model: assets/rune/items/<id>.json, layered with the Rank (docs/art-direction.md, "Runes").
            runes.register(new Rune(
                            new RuneItem(id, Rarity.COMMON, Material.PAPER, id),
                            effect.with(perRank.getAsDouble(), perRank.getAsDouble(), (int) maxRank.getAsDouble()),
                            Set.of(Fit.HOE))
                    .withDescriptionTemplate("specialist_crop", "rune.target.crop." + crop.getKey()));
        }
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

    private static Map<String, Set<Material>> crops() {
        Map<String, Set<Material>> crops = new LinkedHashMap<>();
        crops.put("wheat", Set.of(Material.WHEAT));
        crops.put("carrot", Set.of(Material.CARROTS));
        crops.put("potato", Set.of(Material.POTATOES));
        crops.put("beetroot", Set.of(Material.BEETROOTS));
        crops.put("pumpkin", Set.of(Material.PUMPKIN));
        crops.put("melon", Set.of(Material.MELON));
        crops.put("nether_wart", Set.of(Material.NETHER_WART));
        crops.put("sugar_cane", Set.of(Material.SUGAR_CANE));
        crops.put("cactus", Set.of(Material.CACTUS));
        crops.put("bamboo", Set.of(Material.BAMBOO));
        crops.put("cocoa", Set.of(Material.COCOA));
        crops.put("berries", Set.of(Material.SWEET_BERRY_BUSH, Material.CAVE_VINES, Material.CAVE_VINES_PLANT));
        return crops;
    }
}

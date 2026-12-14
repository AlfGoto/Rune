package com.alfgoto.rune.content.runes;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.foundations.area.Shapes;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.allay.AllayModule;
import com.alfgoto.rune.gameplay.allay.AllayService;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.effects.EffectsModule;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.planting.Replanter;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Heartbeat;
import com.alfgoto.rune.gameplay.runes.HeartbeatModule;
import com.alfgoto.rune.gameplay.runes.RuneLook;
import com.alfgoto.rune.gameplay.runes.RuneSpec;
import com.alfgoto.rune.gameplay.runes.RunesModule;
import com.alfgoto.rune.gameplay.veins.BlockBreaker;
import com.alfgoto.rune.gameplay.veins.BlockBreakerModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

/**
 * Allay Harvester (docs/allay.md, D35), Rare, hoe. One trip = one mature crop: the nearest one within
 * {@code radius} blocks of the player. The Rank sets the cooldown (5 / 4 / 3 / 2 / 1 s). The Allay flies there
 * ({@link AllayService#send}), harvests it through {@link BlockBreaker} with {@link BlockBreaker.Options#ALLAY}
 * (the hoe's passive break effects apply, e.g. area harvest, Fortune; Job XP, Mastery; no durability), replants it
 * with a seed from the player's inventory ({@link Replanter}; none = no replant) and flies back.
 * Numbers: config {@code runes.allay_harvester}.
 */
@AutoService(RuneModule.class)
public final class AllayHarvesterModule implements RuneModule {

    static final String ID = "allay_harvester";

    /** How often the beat checks whether the Rank's cooldown is over (4 ticks = 0.2 s). */
    private static final int CHECK_TICKS = 4;

    /** How many ticks the replant waits for the break (it may be deferred by the shared per-tick budget). */
    private static final int REPLANT_TRIES = 10;

    /** The item that replants each crop (same as the hoe's Replant). */
    private static final Map<Material, Material> SEEDS = Map.of(
            Material.WHEAT, Material.WHEAT_SEEDS,
            Material.CARROTS, Material.CARROT,
            Material.POTATOES, Material.POTATO,
            Material.BEETROOTS, Material.BEETROOT_SEEDS,
            Material.NETHER_WART, Material.NETHER_WART,
            Material.COCOA, Material.COCOA_BEANS);

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                RunesModule.class,
                EffectsModule.class,
                AllayModule.class,
                HeartbeatModule.class,
                BlockBreakerModule.class,
                CustomBlocksModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        var config = ctx.config();
        var interval = config.runeNumber(ID, "interval-seconds");
        var step = config.runeNumber(ID, "interval-step-seconds");
        var min = config.runeNumber(ID, "min-interval-seconds");
        var radius = config.runeNumber(ID, "radius");
        var scanCap = config.runeNumber(ID, "scan-cap");
        var registered = RuneSpec.configured(ctx, ID)
                // Placeholder model: the Allay Rune look is a design ticket (docs/allay.md).
                .model("ore_sense")
                .rarity(Rarity.RARE)
                .fits(Set.of(Fit.HOE))
                .job(CoreJobs.FARMING)
                .look(RuneLook.ALLAY)
                .require("interval-seconds", "interval-step-seconds", "min-interval-seconds", "radius", "scan-cap")
                .describe("seconds", rank -> AllayHarvesterPicks.intervalSeconds(
                        rank, interval.getAsDouble(), step.getAsDouble(), min.getAsDouble()))
                .register();
        if (registered.isEmpty()) {
            return;
        }
        double base = interval.getAsDouble();
        double stepSeconds = step.getAsDouble();
        double minSeconds = min.getAsDouble();
        CooldownService cooldowns = ctx.get(CooldownService.class);
        AllayService allay = ctx.get(AllayService.class);
        allay.registerHeld(ID, Material.IRON_HOE);
        BlockBreaker breaker = ctx.get(BlockBreaker.class);
        CustomBlocks customBlocks = ctx.get(CustomBlocks.class);
        Plugin plugin = ctx.plugin();
        int rad = (int) radius.getAsDouble();
        int cap = (int) scanCap.getAsDouble();
        // The cooldown is the Rank's interval (D35); the beat only checks often whether it is over.
        ctx.get(Heartbeat.class).every(CHECK_TICKS, (player, effects) -> {
            int rank = (int) Stacking.total(ID, effects.tool(player));
            if (rank <= 0 || cooldowns.remaining(player.getUniqueId(), ID) > 0) {
                return;
            }
            if (beat(plugin, player, effects, allay, breaker, customBlocks, rad, cap)) {
                cooldowns.start(player, ID, AllayHarvesterPicks.intervalSeconds(rank, base, stepSeconds, minSeconds));
            }
        });
    }

    /**
     * One trip for one crop. True when a scan ran (the Allay left, or no crop was found): the cooldown starts.
     * False when nothing was scanned (no tool, no Allay, Allay busy): retry at the next check.
     */
    private static boolean beat(
            Plugin plugin,
            Player player,
            ActiveEffects effects,
            AllayService allay,
            BlockBreaker breaker,
            CustomBlocks customBlocks,
            int radius,
            int cap) {
        ItemStack tool = player.getInventory().getItemInMainHand();
        if (!breaker.usable(tool) || allay.allayOf(player).isEmpty() || allay.busy(player)) {
            return false;
        }
        Block center = player.getLocation().getBlock();
        List<Block> candidates = new ArrayList<>();
        for (Shapes.Offset offset : Shapes.sphere(radius, cap)) {
            Block block = offset.of(center);
            if (isTarget(block, customBlocks)) {
                candidates.add(block);
            }
        }
        Optional<Block> picked = AllayHarvesterPicks.nearest(candidates, block -> distanceSquared(block, center));
        if (picked.isEmpty()) {
            // Nothing found: still a full scan, so the cooldown starts (no scan every check).
            return true;
        }
        Block crop = picked.get();
        Location spot = crop.getLocation().add(0.5, 1.0, 0.5);
        return allay.send(player, spot, Material.IRON_HOE, () -> {
            // The player may have swapped tools during the flight: the Rune must still be on the held tool.
            if (Stacking.total(ID, effects.tool(player)) <= 0
                    || !breaker.usable(player.getInventory().getItemInMainHand())) {
                return;
            }
            // The world may have changed during the flight: check again.
            if (!isTarget(crop, customBlocks)) {
                return;
            }
            Material type = crop.getType();
            // Same data (cocoa keeps its facing), back to age 0.
            Ageable young = (Ageable) ((Ageable) crop.getBlockData()).clone();
            young.setAge(0);
            EffectUsedEvent.fire(player, ID, spot, List.of(crop), 0);
            // Tagged ALLAY: the hoe's passive break effects start from this crop (area harvest...), as if the
            // player harvested it. Their blocks stay the Allay's (BlockBreaker). Active Runes never fire.
            breaker.breakAll(player, List.of(crop), BlockBreaker.Options.ALLAY);
            // The break may be deferred by the shared per-tick budget: replant only once the crop is gone,
            // checking each tick (a few tries). The seed comes from the inventory; none = no replant.
            // If the hoe's own Replant planted it already, the spot is taken and nothing is paid twice.
            replantWhenGone(plugin, player, crop, young, SEEDS.get(type), REPLANT_TRIES);
        });
    }

    private static void replantWhenGone(
            Plugin plugin, Player player, Block crop, Ageable young, Material seed, int triesLeft) {
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }
            if (crop.getType().isAir()) {
                Replanter.plant(player, crop, young, seed);
            } else if (triesLeft > 1) {
                replantWhenGone(plugin, player, crop, young, seed, triesLeft - 1);
            }
        });
    }

    /** A mature age crop (never a young one, a berry bush or a Custom Block crop) that has a seed to replant. */
    private static boolean isTarget(Block block, CustomBlocks customBlocks) {
        if (!SEEDS.containsKey(block.getType()) || !(block.getBlockData() instanceof Ageable ageable)) {
            return false;
        }
        return AllayHarvesterPicks.harvestable(block.getType(), ageable.getAge(), ageable.getMaximumAge())
                && customBlocks.at(block).isEmpty();
    }

    private static int distanceSquared(Block a, Block b) {
        int x = a.getX() - b.getX();
        int y = a.getY() - b.getY();
        int z = a.getZ() - b.getZ();
        return x * x + y * y + z * z;
    }
}

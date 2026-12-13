package com.alfgoto.rune.content.customblocks;

import com.alfgoto.rune.content.jobs.CoreJobs;
import com.alfgoto.rune.content.jobs.CoreJobsModule;
import com.alfgoto.rune.foundations.customblocks.CustomBlock;
import com.alfgoto.rune.foundations.customblocks.CustomBlocks;
import com.alfgoto.rune.foundations.customblocks.CustomBlocksModule;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.customblocks.CropRules;
import com.alfgoto.rune.gameplay.customblocks.CustomBlockRules;
import com.alfgoto.rune.gameplay.customblocks.CustomBlockRulesModule;
import com.alfgoto.rune.gameplay.customblocks.OreVein;
import com.alfgoto.rune.gameplay.customblocks.OreVeins;
import com.alfgoto.rune.gameplay.customblocks.SolidRules;
import com.alfgoto.rune.gameplay.items.HarvestTier;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.BlockAction;
import com.alfgoto.rune.gameplay.jobs.BlockActions;
import com.alfgoto.rune.gameplay.jobs.JobsModule;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

/**
 * The first Custom Blocks (ADR 0006): the golden carrot (a Farming crop) and tungsten ore (a Mining ore). Numbers
 * come from {@code custom-blocks.<id>} in the config; a bad value is logged and the default is used.
 */
@AutoService(RuneModule.class)
public final class CustomBlocksContentModule implements RuneModule {

    /** Tungsten ore's reserved note (ADR 0006: 20-24). Never change it: placed and generated blocks keep it. */
    static final int TUNGSTEN_NOTE = 20;

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(
                CustomBlocksModule.class,
                CustomBlockRulesModule.class,
                ItemsModule.class,
                JobsModule.class,
                CoreJobsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        Logger logger = ctx.logger();
        ConfigurationSection root = ctx.plugin().getConfig().getConfigurationSection("custom-blocks");
        if (root == null) {
            logger.severe("Config 'custom-blocks' is missing. Using the defaults.");
            root = new MemoryConfiguration();
        }
        CustomBlocks blocks = ctx.get(CustomBlocks.class);
        CustomBlockRules rules = ctx.get(CustomBlockRules.class);
        BlockActions actions = ctx.get(BlockActions.class);
        ItemRegistry items = ctx.get(ItemRegistry.class);

        // Golden carrot: carrots x10 slower, x10 XP, planted with a golden carrot by a high-level farmer.
        Numbers carrot = new Numbers(root, "golden_carrot", logger);
        blocks.register(CustomBlock.crop("golden_carrot", Material.CARROTS));
        int minDrops = carrot.whole("min-drops", 2, 1, 64);
        rules.addCrop(new CropRules(
                "golden_carrot",
                Material.GOLDEN_CARROT,
                CoreJobs.FARMING,
                carrot.whole("farming-level", 20, 0, 10_000),
                carrot.whole("growth-slowdown", 10, 1, 1000),
                minDrops,
                carrot.whole("max-drops", 4, minDrops, 64)));
        actions.registerCustom("golden_carrot", new BlockAction(CoreJobs.FARMING, carrot.positive("xp", 10)));

        // Tungsten ore: a real Custom ore (D14); no world generation yet.
        Numbers tungsten = new Numbers(root, "tungsten_ore", logger);
        blocks.register(CustomBlock.solid("tungsten_ore", TUNGSTEN_NOTE));
        // Paper underneath, like the Finds: not a block item, so the client never shows a note block when placing.
        items.register(new RuneItem("tungsten_ore", Rarity.EPIC, Material.PAPER, "tungsten_ore"));
        rules.addSolid(new SolidRules(
                "tungsten_ore",
                tungsten.positive("hardness", 10),
                tier(tungsten.section().getString("harvest-tier", "iron"), logger),
                "tungsten_ore",
                TungstenItemsModule.RAW,
                true));
        actions.registerCustom("tungsten_ore", new BlockAction(CoreJobs.MINING, tungsten.positive("xp", 80)));
        // Raw tungsten is what it drops (TungstenItemsModule); the ore item only places it back.
        // World generation (D14 part 2): deepslate only, below Y -40, really rare. New chunks only.
        ctx.get(OreVeins.class).add(tungstenVein(tungsten));

        CustomBlockRulesModule.registerOres(blocks, rules);
    }

    /** The tungsten vein: deepslate only, from the world floor up to vein-max-y (-41 by default). */
    static OreVein tungstenVein(Numbers tungsten) {
        int minSize = tungsten.whole("vein-min-size", 2, 1, 64);
        int minY = tungsten.whole("vein-min-y", -64, -64, -41);
        int maxY = tungsten.whole("vein-max-y", -41, minY, -41);
        return new OreVein(
                "tungsten_ore",
                World.Environment.NORMAL,
                Set.of(Material.DEEPSLATE),
                minY,
                maxY,
                tungsten.chance("vein-chance", 0.04),
                minSize,
                tungsten.whole("vein-max-size", 4, minSize, 64));
    }

    private static HarvestTier tier(String name, Logger logger) {
        for (HarvestTier tier : HarvestTier.values()) {
            if (tier.id().equals(name.toLowerCase(Locale.ROOT))) {
                return tier;
            }
        }
        logger.severe("Config 'custom-blocks.tungsten_ore.harvest-tier' must be stone, iron or diamond. Using iron.");
        return HarvestTier.IRON;
    }

    /** Reads checked numbers from one config section, logging an error and using the default on a bad value. */
    record Numbers(ConfigurationSection root, String id, String path, Logger logger) {

        Numbers(ConfigurationSection root, String id, Logger logger) {
            this(root, id, id, logger);
        }

        ConfigurationSection section() {
            ConfigurationSection section = root.getConfigurationSection(path);
            return section == null ? new MemoryConfiguration() : section;
        }

        int whole(String key, int fallback, int min, int max) {
            Object value = section().get(key);
            if (value == null) {
                return fallback;
            }
            if (value instanceof Integer number && number >= min && number <= max) {
                return number;
            }
            error(key, "a whole number from " + min + " to " + max, fallback);
            return fallback;
        }

        double positive(String key, double fallback) {
            Object value = section().get(key);
            if (value == null) {
                return fallback;
            }
            if (value instanceof Number number && number.doubleValue() > 0 && Double.isFinite(number.doubleValue())) {
                return number.doubleValue();
            }
            error(key, "a number above 0", fallback);
            return fallback;
        }

        double chance(String key, double fallback) {
            Object value = section().get(key);
            if (value == null) {
                return fallback;
            }
            if (value instanceof Number number && number.doubleValue() > 0 && number.doubleValue() <= 1) {
                return number.doubleValue();
            }
            error(key, "a number above 0 and up to 1", fallback);
            return fallback;
        }

        private void error(String key, String expected, Object fallback) {
            logger.severe("Config 'custom-blocks." + path + "." + key + "' must be " + expected + ". Using "
                    + fallback + ".");
        }
    }
}

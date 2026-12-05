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
import java.util.EnumSet;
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
        OreVeins veins = ctx.get(OreVeins.class);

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

        // Tungsten ore: a very rare ore near the bedrock, and even rarer than ancient debris in the Nether.
        Numbers tungsten = new Numbers(root, "tungsten_ore", logger);
        blocks.register(CustomBlock.solid("tungsten_ore", TUNGSTEN_NOTE));
        // A note block underneath, so the item places like a block (then becomes the ore).
        items.register(new RuneItem("tungsten_ore", Rarity.EPIC, Material.NOTE_BLOCK, "tungsten_ore"));
        rules.addSolid(new SolidRules(
                "tungsten_ore",
                tungsten.positive("hardness", 10),
                tier(tungsten.section().getString("harvest-tier", "iron"), logger),
                "tungsten_ore",
                true));
        actions.registerCustom("tungsten_ore", new BlockAction(CoreJobs.MINING, tungsten.positive("xp", 80)));
        veins.add(vein(tungsten, "overworld", World.Environment.NORMAL,
                EnumSet.of(Material.DEEPSLATE, Material.TUFF), -64, -58, 0.08, 1, 3));
        veins.add(vein(tungsten, "nether", World.Environment.NETHER,
                EnumSet.of(Material.NETHERRACK, Material.BASALT, Material.BLACKSTONE), 8, 22, 0.1, 1, 2));

        CustomBlockRulesModule.registerOres(blocks, rules);
    }

    private static OreVein vein(
            Numbers numbers,
            String name,
            World.Environment environment,
            Set<Material> replaces,
            int minY,
            int maxY,
            double chance,
            int minSize,
            int maxSize) {
        Numbers vein = numbers.child("veins." + name);
        int low = vein.whole("min-y", minY, -2048, 2048);
        int size = vein.whole("min-size", minSize, 1, 64);
        return new OreVein(
                numbers.id(),
                environment,
                replaces,
                low,
                vein.whole("max-y", maxY, low, 2048),
                vein.chance("chance", chance),
                size,
                vein.whole("max-size", maxSize, size, 64));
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
    private record Numbers(ConfigurationSection root, String id, String path, Logger logger) {

        Numbers(ConfigurationSection root, String id, Logger logger) {
            this(root, id, id, logger);
        }

        Numbers child(String sub) {
            return new Numbers(root, id, path + "." + sub, logger);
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
            if (value instanceof Number number && number.doubleValue() >= 0 && number.doubleValue() <= 1) {
                return number.doubleValue();
            }
            error(key, "a number from 0 to 1", fallback);
            return fallback;
        }

        private void error(String key, String expected, Object fallback) {
            logger.severe("Config 'custom-blocks." + path + "." + key + "' must be " + expected + ". Using "
                    + fallback + ".");
        }
    }
}

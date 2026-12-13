package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.gameplay.detection.OrePing;
import com.alfgoto.rune.gameplay.detection.OrePull;
import com.alfgoto.rune.gameplay.detection.SonarPing;
import com.alfgoto.rune.gameplay.drops.BonusGemsListener;
import com.alfgoto.rune.gameplay.drops.BountifulGourdsListener;
import com.alfgoto.rune.gameplay.drops.DoubleHarvestListener;
import com.alfgoto.rune.gameplay.drops.MagnetListener;
import com.alfgoto.rune.gameplay.drops.TripleLogsListener;
import com.alfgoto.rune.gameplay.drops.TripleOresListener;
import com.alfgoto.rune.gameplay.durability.DarknessRepair;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.Codex;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ItemsModule;
import com.alfgoto.rune.gameplay.items.RelicParticle;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.items.TraitBinding;
import com.alfgoto.rune.gameplay.runes.HeldTraits;
import com.alfgoto.rune.gameplay.woodcutting.AxeTraits;
import com.alfgoto.rune.gameplay.woodcutting.LeafRules;
import com.alfgoto.rune.gameplay.woodcutting.RelicTraits;
import com.alfgoto.rune.gameplay.woodcutting.ReplantRules;
import com.alfgoto.rune.text.Rarity;
import com.google.auto.service.AutoService;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/** Registers the core items into the ItemRegistry: test items (with the test axe), and the Components. */
@AutoService(RuneModule.class)
public final class CoreItemsModule implements RuneModule {

    @Override
    public Set<Class<? extends RuneModule>> dependsOn() {
        return Set.of(ItemsModule.class);
    }

    @Override
    public void enable(RuneContext ctx) {
        ItemRegistry items = ctx.get(ItemRegistry.class);
        // Uses the test model of the resource pack (assets/rune/items/test_rune.json).
        items.register(new RuneItem("test_item", Rarity.COMMON, Material.PAPER, "test_rune"));
        // Common = stone Harvest Tier: it mines iron ore but gives no drops on diamond ore.
        // Shows the Flint Pickaxe texture so the pack can be checked in game.
        items.register(RuneItem.tool("test_pickaxe", Rarity.COMMON, ToolKind.PICKAXE, "flint_pickaxe", ToolSpec.DEFAULT));
        // Common axe, same as the test pickaxe. Shows the Flint Hatchet texture.
        items.register(RuneItem.tool("test_axe", Rarity.COMMON, ToolKind.AXE, "flint_hatchet", ToolSpec.DEFAULT));
        // Test content for Traits (#178): smelt 100 + efficiency -20 (slower), Capacity -1.
        items.register(RuneItem.tool(
                "test_trait_pickaxe",
                Rarity.COMMON,
                ToolKind.PICKAXE,
                "flint_pickaxe",
                ToolSpec.DEFAULT.withTrait(
                        "test_trait", -1, TraitBinding.always("smelt", 100), TraitBinding.always("efficiency", -20))
                        .described("smelt", 100)
                        .described("slower", 20)));
        // Common test armor set (helmet, chestplate, leggings, boots): leather protection, 3 slots, Capacity 18
        // (fits 3 test_rune at max Rank, cost 6 each, so stacking can be tested). Test fixture numbers, not
        // balancing. Test item: keeps the test model.
        items.register(RuneItem.armor("test_helmet", Rarity.COMMON, "test_rune", testArmor(ArmorKind.HELMET)));
        items.register(RuneItem.armor("test_chestplate", Rarity.COMMON, "test_rune", testArmor(ArmorKind.CHESTPLATE)));
        items.register(RuneItem.armor("test_leggings", Rarity.COMMON, "test_rune", testArmor(ArmorKind.LEGGINGS)));
        items.register(RuneItem.armor("test_boots", Rarity.COMMON, "test_rune", testArmor(ArmorKind.BOOTS)));
        // The Rune Codex (soulbound, opens the menus). Model: assets/rune/items/rune_codex.json.
        items.register(new RuneItem(Codex.ID, Rarity.COMMON, Material.BOOK, Codex.ID));
        startPickaxes(items, ctx.config());
        startAxes(items, ctx.config());
        startShovels(items, ctx.config());
        startHoes(items, ctx.config());
        lootPickaxes(items, ctx.config());
        epicPickaxes(items, ctx.config());
        legendaryPickaxes(items, ctx.config());
        woodcuttingAxes(items, ctx.config());
        woodcuttingRelics(items, ctx.config());
        miningRelics(items, ctx.config());
        excavationRelics(items, ctx.config());
        // Detection pickaxe. Bone: Uncommon, iron tier, Capacity 6. Number in config: runes.ore_sense.base.
        double oreSense = ctx.config().runeNumber("ore_sense", "base").orElse(5);
        items.register(RuneItem.tool("bone_pickaxe", Rarity.UNCOMMON, ToolKind.PICKAXE, "bone_pickaxe",
                ToolSpec.DEFAULT.withTrait("bone_pickaxe", 0, TraitBinding.always("ore_sense", oreSense))
                        .described("chance", oreSense)
                        .described("radius", ctx.config().runeNumber("ore_sense", "radius").orElse(8))));
        // The 7 Components (docs/jobs/mining.md). Rarity follows what each one is used by.
        // Paper base: vanilla Map/Book recipes would accept it as paper (open, see design-decisions.md).
        component(items, "reinforced_handle", Rarity.UNCOMMON);
        component(items, "reinforced_lining", Rarity.UNCOMMON);
        component(items, "gem_setting", Rarity.RARE);
        component(items, "echo_lens", Rarity.RARE);
        component(items, "deep_core", Rarity.EPIC);
        component(items, "abyssal_plate", Rarity.EPIC);
        component(items, "legendary_core", Rarity.LEGENDARY);
    }

    /**
     * The Obsidian and Tunneler Pickaxes (docs/jobs/mining.md): Epic, diamond tier. Obsidian is nearly unbreakable
     * (a big Unbreaking value) and slow, Capacity +3. Tunneler mines 3x3 (done by {@link TunnelerListener}), is slower
     * and wears faster (every block of the 3x3 costs durability), Capacity -3. Numbers: config
     * {@code traits.obsidian_pickaxe} and {@code traits.tunneler}.
     */
    /** A test armor piece: 3 slots, Capacity 18, everything else from Rarity. */
    private static ArmorSpec testArmor(ArmorKind kind) {
        return new ArmorSpec(kind, null, null, null, 3, 18, null);
    }

    private static void epicPickaxes(ItemRegistry items, RuneConfig config) {
        double unbreaking = config.traitNumber("obsidian_pickaxe", "unbreaking_percent");
        double obsidianSlower = config.traitNumber("obsidian_pickaxe", "slower_percent");
        items.register(RuneItem.tool("obsidian_pickaxe", Rarity.EPIC, ToolKind.PICKAXE, "obsidian_pickaxe",
                ToolSpec.DEFAULT.withTrait("obsidian_pickaxe", 3,
                        TraitBinding.always("unbreaking", unbreaking), TraitBinding.always("efficiency", -obsidianSlower))
                        .described("unbreaking", unbreaking)
                        .described("slower", obsidianSlower)));
        double tunnelerSlower = config.traitNumber("tunneler", "slower_percent");
        items.register(RuneItem.tool("tunneler", Rarity.EPIC, ToolKind.PICKAXE, "tunneler",
                ToolSpec.DEFAULT.withTrait("tunneler", -3,
                        TraitBinding.always(TunnelerListener.EFFECT_ID, 1) /* on/off flag */,
                        TraitBinding.always("efficiency", -tunnelerSlower))
                        .described("slower", tunnelerSlower)));
    }

    /**
     * Briseroc (docs/jobs/mining.md): Legendary, diamond tier, Capacity 18. It keeps the Obsidian Unbreaking (not
     * its slowness), has a chance to triple ores, mines faster and repairs itself in total darkness. Numbers: config
     * {@code traits.briseroc}.
     */
    private static void legendaryPickaxes(ItemRegistry items, RuneConfig config) {
        double tripled = config.traitNumber("briseroc", "triple-ores");
        double speed = config.traitNumber("briseroc", "speed");
        double unbreaking = config.traitNumber("obsidian_pickaxe", "unbreaking_percent");
        double repair = config.traitNumber("briseroc", "repair_per_second");
        items.register(RuneItem.tool("briseroc", Rarity.LEGENDARY, ToolKind.PICKAXE, "briseroc",
                ToolSpec.DEFAULT.withTrait("briseroc", 0,
                        TraitBinding.always("unbreaking", unbreaking),
                        TraitBinding.always(TripleOresListener.ID, tripled),
                        TraitBinding.always("efficiency", speed),
                        TraitBinding.always(DarknessRepair.ID, repair))
                        .described("unbreaking", unbreaking)
                        .described("triple", tripled)
                        .described("speed", speed)));
    }

    /**
     * The Mining Relics (docs/jobs/mining.md): Legendary, diamond tier, no recipe (found in loot only, see config
     * {@code structure-loot}). Warden Pickaxe: pings a sonar by itself of {@code traits.warden_pickaxe.radius}
     * blocks (done by {@code SonarPing}). Starbreaker: mines 5x5 (done by {@link TunnelerListener}) and, unlike
     * the Tunneler, is not slower.
     */
    private static void miningRelics(ItemRegistry items, RuneConfig config) {
        double radius = config.traitNumber("warden_pickaxe", "radius");
        items.register(RuneItem.tool("warden_pickaxe", Rarity.LEGENDARY, ToolKind.PICKAXE, "warden_pickaxe",
                ToolSpec.DEFAULT.withTrait("warden_pickaxe", 0, TraitBinding.always(SonarPing.EFFECT_ID, radius))
                        .described("radius", radius)
                        .withParticles(RelicLooks.WARDEN_PICKAXE)));
        items.register(RuneItem.tool("starbreaker", Rarity.LEGENDARY, ToolKind.PICKAXE, "starbreaker",
                ToolSpec.DEFAULT.withTrait("starbreaker", 0,
                        TraitBinding.always(TunnelerListener.WIDE_EFFECT_ID, 1) /* on/off flag */)
                        .withParticles(RelicLooks.STARBREAKER)));
        // The Fused Relic: the Starbreaker's 5x5, a sonar on every ore mined, and the click that pulls outlined ores.
        items.register(RuneItem.tool("worldheart", Rarity.LEGENDARY, ToolKind.PICKAXE, "worldheart",
                ToolSpec.DEFAULT.withTrait("worldheart", 0,
                        TraitBinding.always(TunnelerListener.WIDE_EFFECT_ID, 1) /* on/off flag */,
                        TraitBinding.always(OrePing.EFFECT_ID, config.traitNumber("worldheart", "ping-radius")),
                        TraitBinding.always(OrePull.EFFECT_ID, config.traitNumber("worldheart", "pull-radius")))
                        .described("ping", config.traitNumber("worldheart", "ping-radius"))
                        .described("pull", config.traitNumber("worldheart", "pull-radius"))
                        .withParticles(RelicLooks.WORLDHEART)));
    }

    /** The Woodcutting axes with a recipe (docs/jobs/woodcutting.md). Tier and Capacity follow the Rarity. */
    private static void woodcuttingAxes(ItemRegistry items, RuneConfig config) {
        harvestAxes(items, config);
        unbreakingLine(items, config);
    }

    /**
     * Heartwood and Elder Axe (docs/jobs/woodcutting.md). Heartwood: Epic, diamond tier, Capacity 14 +3,
     * nearly unbreakable (a big Unbreaking) and slow. Elder Axe (mirrors Briseroc): Legendary, Capacity 18, the Heartwood
     * Unbreaking without its slowness, triple logs, faster, self-repair under leaves (see LeafRepairListener). Numbers:
     * config {@code traits.heartwood_axe}, {@code traits.elder_axe}.
     */
    private static void unbreakingLine(ItemRegistry items, RuneConfig config) {
        double unbreaking = config.traitNumber("heartwood_axe", "unbreaking_percent");
        double slower = config.traitNumber("heartwood_axe", "slower_percent");
        int heartwoodCapacity = (int) config.traitNumber("heartwood_axe", "capacity_bonus");
        items.register(RuneItem.tool("heartwood_axe", Rarity.EPIC, ToolKind.AXE, "heartwood_axe",
                ToolSpec.DEFAULT.withTrait("heartwood_axe", heartwoodCapacity,
                        TraitBinding.always("unbreaking", unbreaking), TraitBinding.always("efficiency", -slower))
                        .described("unbreaking", unbreaking)
                        .described("slower", slower)));

        // Elder Axe mirrors Briseroc: the Heartwood Unbreaking (not its slowness), triple logs, faster, self-repair.
        axe(items, "elder_axe", Rarity.LEGENDARY,
                Map.of(
                        "unbreaking", unbreaking,
                        "triple", config.traitNumber("elder_axe", "triple_log_percent"),
                        "speed", config.traitNumber("elder_axe", "speed")),
                TraitBinding.always("unbreaking", unbreaking),
                TraitBinding.always(TripleLogsListener.ID, config.traitNumber("elder_axe", "triple_log_percent")),
                TraitBinding.always("efficiency", config.traitNumber("elder_axe", "speed")),
                TraitBinding.always(AxeTraits.LEAF_SELF_REPAIR,
                        config.traitNumber("elder_axe", "repair_per_second")));
    }

    /**
     * The harvest line (docs/jobs/woodcutting.md): Orchard (more apples and saplings), Golden Bough (golden
     * apples from oak leaves) and Verdant (replants a sapling). Numbers in config
     * ({@code traits.orchard_axe}, {@code traits.golden_bough}). Tier and Capacity follow the Rarity.
     */
    private static void harvestAxes(ItemRegistry items, RuneConfig config) {
        double orchard = config.traitNumber("orchard_axe", "orchard_percent");
        double golden = config.traitNumber("golden_bough", "golden_apple_percent");
        double enchanted = config.traitNumber("golden_bough", "enchanted_golden_apple_percent");
        axe(items, "orchard_axe", Rarity.UNCOMMON, Map.of("orchard", orchard),
                TraitBinding.always(LeafRules.ORCHARD, orchard));
        axe(
                items,
                "golden_bough",
                Rarity.RARE,
                Map.of("golden", golden, "enchanted", enchanted),
                TraitBinding.always(LeafRules.GOLDEN_APPLE, golden),
                TraitBinding.always(LeafRules.ENCHANTED_GOLDEN_APPLE, enchanted));
        axe(items, "verdant_axe", Rarity.EPIC, TraitBinding.always(ReplantRules.REPLANT, 1));
    }

    /**
     * The four Woodcutting Relics (docs/jobs/woodcutting.md): Legendary axes that cannot be crafted. Found in
     * structure chests (config {@code structure-loot}). Numbers are in config under {@code traits}.
     */
    private static void woodcuttingRelics(ItemRegistry items, RuneConfig config) {
        // Timberfall: fells the whole tree (value = safety cap on blocks); drops go straight to the inventory.
        axe(items, "timberfall", Rarity.LEGENDARY,
                Map.of("radius", config.traitNumber(RelicTraits.TIMBERFALL, "magnet_radius")),
                RelicLooks.TIMBERFALL,
                TraitBinding.always(
                        RelicTraits.TIMBERFALL, config.traitNumber(RelicTraits.TIMBERFALL, "max_blocks")),
                TraitBinding.always(MagnetListener.ID, config.traitNumber(RelicTraits.TIMBERFALL, "magnet_radius")));
        axe(items, "evokers_hatchet", Rarity.LEGENDARY,
                Map.of(
                        "range", config.traitNumber("evokers_hatchet", "range"),
                        "cooldown", config.traitNumber("evokers_hatchet", "cooldown_seconds")),
                RelicLooks.EVOKERS_HATCHET,
                TraitBinding.always(RelicTraits.FANG_LINE, 1));
        axe(items, "creaking_axe", Rarity.LEGENDARY,
                Map.of("radius", config.traitNumber("freeze_gazers", "radius")),
                RelicLooks.CREAKING_AXE,
                TraitBinding.always(RelicTraits.FREEZE_GAZERS, 1));
        axe(items, "motherroot", Rarity.LEGENDARY, Map.of(), RelicLooks.MOTHERROOT,
                TraitBinding.always(RelicTraits.REGROW, 1));

        // Fused Relics (docs/jobs/woodcutting.md): Legendary, no Blueprint, made from two Relics.
        // Worldfeller: a wave of fangs fells every tree in a cone; the drops go straight to the inventory.
        axe(items, "worldfeller", Rarity.LEGENDARY,
                Map.of(
                        "range", config.traitNumber("worldfeller", "range"),
                        "cooldown", config.traitNumber("worldfeller", "cooldown_seconds")),
                RelicLooks.WORLDFELLER,
                TraitBinding.always(RelicTraits.FANG_WAVE, 1),
                TraitBinding.always(MagnetListener.ID, config.traitNumber("worldfeller", "magnet_radius")));
        // Grovewarden: forest regeneration and resistance, frozen gazers, instant regrowth.
        axe(items, "grovewarden", Rarity.LEGENDARY,
                Map.of(
                        "regeneration", config.traitNumber("forest_guard", "regeneration_level"),
                        "resistance", config.traitNumber("forest_guard", "resistance_level")),
                RelicLooks.GROVEWARDEN,
                TraitBinding.always(RelicTraits.FOREST_GUARD, 1),
                TraitBinding.always(RelicTraits.FREEZE_GAZERS, 1),
                TraitBinding.always(RelicTraits.REGROW, 1));
    }

    /**
     * The Flint, Coal and Ironbound Pickaxes (docs/jobs/mining.md). Numbers are in config
     * ({@code traits.flint_pickaxe}, {@code traits.coal_pickaxe}, {@code traits.ironbound_pickaxe}).
     */
    private static void startPickaxes(ItemRegistry items, RuneConfig config) {
        // Flint: Common, stone tier, Capacity 3. Fortune, mines slower.
        double fortune = config.traitNumber("flint_pickaxe", "fortune");
        double slower = config.traitNumber("flint_pickaxe", "slower_percent");
        items.register(RuneItem.tool("flint_pickaxe", Rarity.COMMON, ToolKind.PICKAXE, "flint_pickaxe",
                ToolSpec.DEFAULT.withTrait("flint_pickaxe", 0,
                        TraitBinding.always("fortune", fortune), TraitBinding.always("efficiency", -slower))
                        .described("fortune", fortune)
                        .described("slower", slower)));
        // Coal: Common, stone tier, Capacity 3 -1. Mines faster, lower durability.
        double faster = config.traitNumber("coal_pickaxe", "faster_percent");
        int coalDurability = (int) config.traitNumber("coal_pickaxe", "durability");
        items.register(RuneItem.tool("coal_pickaxe", Rarity.COMMON, ToolKind.PICKAXE, "coal_pickaxe",
                withDurability(ToolSpec.DEFAULT.withTrait("coal_pickaxe", -1, TraitBinding.always("efficiency", faster))
                                .described("faster", faster)
                                .described("durability", coalDurability),
                        coalDurability)));
        // Ironbound: Uncommon, iron tier, Capacity 6 +2. Plain, very durable.
        int ironboundDurability = (int) config.traitNumber("ironbound_pickaxe", "durability");
        items.register(RuneItem.tool("ironbound_pickaxe", Rarity.UNCOMMON, ToolKind.PICKAXE, "ironbound_pickaxe",
                withDurability(ToolSpec.DEFAULT.withTrait("ironbound_pickaxe", 2)
                        .described("durability", ironboundDurability), ironboundDurability)));
    }

    /**
     * The Loot line (docs/jobs/mining.md): Magnetite, Geode and Ender. Numbers are in config
     * ({@code traits.magnetite_pickaxe.radius}, {@code traits.geode_pickaxe.bonus_gem_percent}).
     */
    private static void lootPickaxes(ItemRegistry items, RuneConfig config) {
        // Magnetite: Uncommon, iron tier, Capacity 6. Magnet: drops are pulled to the inventory.
        double radius = config.traitNumber("magnetite_pickaxe", "radius");
        items.register(RuneItem.tool("magnetite_pickaxe", Rarity.UNCOMMON, ToolKind.PICKAXE, "magnetite_pickaxe",
                ToolSpec.DEFAULT.withTrait("magnetite_pickaxe", 0, TraitBinding.always(MagnetListener.ID, radius))
                        .described("radius", radius)));
        // Geode: Rare, diamond tier, Capacity 10. Chance for bonus gems.
        double gems = config.traitNumber("geode_pickaxe", "bonus_gem_percent");
        items.register(RuneItem.tool("geode_pickaxe", Rarity.RARE, ToolKind.PICKAXE, "geode_pickaxe",
                ToolSpec.DEFAULT.withTrait("geode_pickaxe", 0, TraitBinding.always(BonusGemsListener.ID, gems))
                        .described("gems", gems)));
        // Ender: Epic, diamond tier, Capacity 14. Drops go to the Ender Chest (on/off flag).
        items.register(RuneItem.tool("ender_pickaxe", Rarity.EPIC, ToolKind.PICKAXE, "ender_pickaxe",
                ToolSpec.DEFAULT.withTrait("ender_pickaxe", 0, TraitBinding.always(MagnetListener.ENDER, 1))));
    }

    /**
     * The Flint Hatchet, Stone Hatchet and Woodsman's Axe (docs/jobs/woodcutting.md). Numbers are in config
     * ({@code traits.flint_hatchet}, {@code traits.stone_hatchet}, {@code traits.woodsmans_axe}).
     */
    private static void startAxes(ItemRegistry items, RuneConfig config) {
        // Flint Hatchet: Common, stone tier, Capacity 3. Chance of +1 log (Fortune), mines slower.
        double fortune = config.traitNumber("flint_hatchet", "fortune");
        double slower = config.traitNumber("flint_hatchet", "slower_percent");
        items.register(RuneItem.tool("flint_hatchet", Rarity.COMMON, ToolKind.AXE, "flint_hatchet",
                ToolSpec.DEFAULT.withTrait("flint_hatchet", 0,
                        TraitBinding.always("fortune", fortune), TraitBinding.always("efficiency", -slower))
                        .described("fortune", fortune)
                        .described("slower", slower)));
        // Stone Hatchet: Common, stone tier, Capacity 3 -1. Faster, less durable.
        double faster = config.traitNumber("stone_hatchet", "faster_percent");
        int stoneDurability = (int) config.traitNumber("stone_hatchet", "durability");
        items.register(RuneItem.tool("stone_hatchet", Rarity.COMMON, ToolKind.AXE, "stone_hatchet",
                withDurability(ToolSpec.DEFAULT.withTrait("stone_hatchet", -1, TraitBinding.always("efficiency", faster))
                                .described("faster", faster)
                                .described("durability", stoneDurability),
                        stoneDurability)));
        // Woodsman's Axe: Uncommon, iron tier, Capacity 6 +2. Plain, very durable.
        int woodsmanDurability = (int) config.traitNumber("woodsmans_axe", "durability");
        items.register(RuneItem.tool("woodsmans_axe", Rarity.UNCOMMON, ToolKind.AXE, "woodsmans_axe",
                withDurability(ToolSpec.DEFAULT.withTrait("woodsmans_axe", 2)
                        .described("durability", woodsmanDurability), woodsmanDurability)));
    }

    /**
     * The first shovels (docs/jobs/excavation.md), same shape as the first axes. Flint Spade: Common, stone tier,
     * Capacity 3, chance of +1 drop (Fortune), digs slower. Stone Spade: Capacity 3 -1, faster, less durable.
     * Numbers: config traits.flint_spade and traits.stone_spade.
     */
    private static void startShovels(ItemRegistry items, RuneConfig config) {
        double fortune = config.traitNumber("flint_spade", "fortune");
        double slower = config.traitNumber("flint_spade", "slower_percent");
        items.register(RuneItem.tool("flint_spade", Rarity.COMMON, ToolKind.SHOVEL, "flint_spade",
                ToolSpec.DEFAULT.withTrait("flint_spade", 0,
                        TraitBinding.always("fortune", fortune), TraitBinding.always("efficiency", -slower))
                        .described("fortune", fortune)
                        .described("slower", slower)));
        double faster = config.traitNumber("stone_spade", "faster_percent");
        int durability = (int) config.traitNumber("stone_spade", "durability");
        items.register(RuneItem.tool("stone_spade", Rarity.COMMON, ToolKind.SHOVEL, "stone_spade",
                withDurability(ToolSpec.DEFAULT.withTrait("stone_spade", -1, TraitBinding.always("efficiency", faster))
                                .described("faster", faster)
                                .described("durability", durability),
                        durability)));
        // Ironbound Shovel: Uncommon, iron tier, Capacity 6 +2. Plain, very durable.
        int ironboundDurability = (int) config.traitNumber("ironbound_shovel", "durability");
        items.register(RuneItem.tool("ironbound_shovel", Rarity.UNCOMMON, ToolKind.SHOVEL, "ironbound_shovel",
                withDurability(ToolSpec.DEFAULT.withTrait("ironbound_shovel", 2)
                        .described("durability", ironboundDurability), ironboundDurability)));
        // Sapper's Shovel: Epic, diamond tier, Capacity 14 +3. Nearly unbreakable (Unbreaking) and slow (negative efficiency).
        double sapperUnbreaking = config.traitNumber("sappers_shovel", "unbreaking_percent");
        double sapperSlower = config.traitNumber("sappers_shovel", "slower_percent");
        int sapperCapacity = (int) config.traitNumber("sappers_shovel", "capacity_bonus");
        items.register(RuneItem.tool("sappers_shovel", Rarity.EPIC, ToolKind.SHOVEL, "sappers_shovel",
                ToolSpec.DEFAULT.withTrait("sappers_shovel", sapperCapacity,
                        TraitBinding.always("unbreaking", sapperUnbreaking), TraitBinding.always("efficiency", -sapperSlower))
                        .described("unbreaking", sapperUnbreaking)
                        .described("slower", sapperSlower)));
    }

    /**
     * The first hoes (docs/jobs/farming.md), same shape as the first shovels. Flint Hoe: Common, stone tier,
     * Capacity 3, chance of +1 drop (Fortune), mines slower. Stone Hoe: Capacity 3 -1, faster, less durable.
     * Numbers: config traits.flint_hoe and traits.stone_hoe.
     */
    private static void startHoes(ItemRegistry items, RuneConfig config) {
        double fortune = config.traitNumber("flint_hoe", "fortune");
        double slower = config.traitNumber("flint_hoe", "slower_percent");
        items.register(RuneItem.tool("flint_hoe", Rarity.COMMON, ToolKind.HOE, "flint_hoe",
                ToolSpec.DEFAULT.withTrait("flint_hoe", 0,
                        TraitBinding.always("fortune", fortune), TraitBinding.always("efficiency", -slower))
                        .described("fortune", fortune)
                        .described("slower", slower)));
        double faster = config.traitNumber("stone_hoe", "faster_percent");
        int durability = (int) config.traitNumber("stone_hoe", "durability");
        items.register(RuneItem.tool("stone_hoe", Rarity.COMMON, ToolKind.HOE, "stone_hoe",
                withDurability(ToolSpec.DEFAULT.withTrait("stone_hoe", -1, TraitBinding.always("efficiency", faster))
                                .described("faster", faster)
                                .described("durability", durability),
                        durability)));
        // Farmer's Hoe: Uncommon, iron tier, Capacity 6 +2. Plain, very durable.
        int farmersCapacity = (int) config.traitNumber("farmers_hoe", "capacity");
        int farmersDurability = (int) config.traitNumber("farmers_hoe", "durability");
        items.register(RuneItem.tool("farmers_hoe", Rarity.UNCOMMON, ToolKind.HOE, "farmers_hoe",
                withDurability(ToolSpec.DEFAULT.withTrait("farmers_hoe", farmersCapacity)
                        .described("durability", farmersDurability), farmersDurability)));
        // Cornucopia Hoe: Rare, diamond tier, Capacity 10. Grown pumpkins and melons drop extra.
        double gourds = config.traitNumber("cornucopia_hoe", "extra_percent");
        items.register(RuneItem.tool("cornucopia_hoe", Rarity.RARE, ToolKind.HOE, "cornucopia_hoe",
                ToolSpec.DEFAULT.withTrait("cornucopia_hoe", 0,
                        TraitBinding.always(BountifulGourdsListener.ID, gourds))
                        .described("extra", gourds)));
        // Horn of Plenty (Blueprint, Farming 22): Legendary, diamond tier, Capacity 18. Keeps the Cornucopia extras,
        // adds Unbreaking (no slowness), a chance to double a harvest and speed on hoe blocks and slow crops.
        double hornUnbreaking = config.traitNumber("horn_of_plenty", "unbreaking_percent");
        double hornDouble = config.traitNumber("horn_of_plenty", "double_percent");
        double hornSpeed = config.traitNumber("horn_of_plenty", "speed");
        items.register(RuneItem.tool("horn_of_plenty", Rarity.LEGENDARY, ToolKind.HOE, "horn_of_plenty",
                ToolSpec.DEFAULT.withTrait("horn_of_plenty", 0,
                        TraitBinding.always("unbreaking", hornUnbreaking),
                        TraitBinding.always(BountifulGourdsListener.ID, gourds),
                        TraitBinding.always(DoubleHarvestListener.ID, hornDouble),
                        TraitBinding.always("efficiency", hornSpeed))
                        .described("unbreaking", hornUnbreaking)
                        .described("extra", gourds)
                        .described("double", hornDouble)
                        .described("speed", hornSpeed)));
    }

    /**
     * The Excavation Relics (docs/jobs/excavation.md): Legendary, diamond tier, no recipe (found in loot only, see
     * config {@code structure-loot}). Tidecarver: digs a sphere of {@code traits.tidecarver.radius} (done by
     * {@link SphereDigListener}) and is not slowed underwater.
     */
    private static void excavationRelics(ItemRegistry items, RuneConfig config) {
        double radius = config.traitNumber("tidecarver", "radius");
        items.register(RuneItem.tool("tidecarver", Rarity.LEGENDARY, ToolKind.SHOVEL, "tidecarver",
                ToolSpec.DEFAULT.withTrait("tidecarver", 0,
                        TraitBinding.always(SphereDigListener.EFFECT_ID, radius),
                        TraitBinding.always(HeldTraits.NO_WATER_PENALTY, 1))
                        .described("radius", radius)
                        .withParticles(RelicLooks.TIDECARVER)));
    }

    private static ToolSpec withDurability(ToolSpec spec, int durability) {
        return spec.withDurability(durability);
    }

    private static void axe(ItemRegistry items, String id, Rarity rarity, TraitBinding... bindings) {
        axe(items, id, rarity, Map.of(), bindings);
    }

    /** An axe whose Trait description uses {@code values} (name → number, from the config). */
    private static void axe(
            ItemRegistry items, String id, Rarity rarity, Map<String, Double> values, TraitBinding... bindings) {
        axe(items, id, rarity, values, new RelicParticle[0], bindings);
    }

    /** A Relic axe: like {@link #axe} with the particles it shows while held. */
    private static void axe(
            ItemRegistry items,
            String id,
            Rarity rarity,
            Map<String, Double> values,
            RelicParticle[] particles,
            TraitBinding... bindings) {
        ToolSpec spec = ToolSpec.DEFAULT.withTrait(id, 0, bindings).withParticles(particles);
        for (Map.Entry<String, Double> value : values.entrySet()) {
            spec = spec.described(value.getKey(), value.getValue());
        }
        items.register(RuneItem.tool(id, rarity, ToolKind.AXE, id, spec));
    }

    private static void component(ItemRegistry items, String id, Rarity rarity) {
        items.register(new RuneItem(id, rarity, Material.PAPER, id));
    }
}

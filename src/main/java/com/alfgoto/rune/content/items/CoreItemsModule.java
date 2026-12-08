package com.alfgoto.rune.content.items;

import com.alfgoto.rune.foundations.config.ArmorConfig;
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

/** Registers the core items into the ItemRegistry: test items (with the test axe), the Components and the first Mining armor. */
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
        // Test content for Traits (#178): smelt 100 + haste -20 (slower), Capacity -1.
        items.register(RuneItem.tool(
                "test_trait_pickaxe",
                Rarity.COMMON,
                ToolKind.PICKAXE,
                "flint_pickaxe",
                ToolSpec.DEFAULT.withTrait(
                        "test_trait", -1, TraitBinding.always("smelt", 100), TraitBinding.always("haste", -20))
                        .described("smelt", 100)
                        .described("slower", 20)));
        // Common helmet: leather protection, 1 slot, Capacity 3. Test item: keeps the test model.
        items.register(RuneItem.armor("test_helmet", Rarity.COMMON, "test_rune", ArmorSpec.of(ArmorKind.HELMET)));
        miningArmor(items, ctx.config().armor());
        // The Rune Codex (soulbound, opens the menus). Model: assets/rune/items/rune_codex.json.
        items.register(new RuneItem(Codex.ID, Rarity.COMMON, Material.BOOK, Codex.ID));
        startPickaxes(items, ctx.config());
        startAxes(items, ctx.config());
        startShovels(items, ctx.config());
        startHoes(items, ctx.config());
        lootPickaxes(items, ctx.config());
        biomePickaxes(items, ctx.config().tools());
        epicPickaxes(items, ctx.config());
        legendaryPickaxes(items, ctx.config());
        woodcuttingAxes(items, ctx.config());
        woodcuttingRelics(items, ctx.config());
        miningRelics(items, ctx.config());
        excavationRelics(items, ctx.config());
        // Detection pickaxes. Bone: Uncommon, iron tier, Capacity 6. Echo: Rare, iron tier (-1), Capacity 10 +2.
        // Numbers are in config: runes.ore_sense.base (Bone's chance), runes.speed.affinity.per-rank (Deep Dark).
        double oreSense = ctx.config().runeNumber("ore_sense", "base").orElse(5);
        items.register(RuneItem.tool("bone_pickaxe", Rarity.UNCOMMON, ToolKind.PICKAXE, "bone_pickaxe",
                ToolSpec.DEFAULT.withTrait("bone_pickaxe", 0, TraitBinding.always("ore_sense", oreSense))
                        .described("chance", oreSense)
                        .described("radius", ctx.config().runeNumber("ore_sense", "radius").orElse(8))));
        // The Echo's Capacity modifier is runes.echo_ping.capacity-modifier (default 2).
        int echoCapacity = (int) ctx.config().runeNumber("echo_ping", "capacity-modifier").orElse(2);
        items.register(RuneItem.tool("echo_pickaxe", Rarity.RARE, ToolKind.PICKAXE, "echo_pickaxe",
                ToolSpec.DEFAULT.withTierOffset(-1).withTrait("echo_pickaxe", echoCapacity,
                        TraitBinding.always("affinity_deep_dark", ctx.config().speedRunes().affinityPerRank()),
                        TraitBinding.always("echo_ping", 1) /* on/off flag: any value above 0 */)
                        .described("affinity", ctx.config().speedRunes().affinityPerRank())
                        .described("radius", ctx.config().runeNumber("echo_ping", "radius").orElse(12))
                        .described("interval", ctx.config().runeNumber("echo_ping", "interval-seconds").orElse(10))));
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
     * The biome pickaxes (docs/jobs/mining.md): an Affinity Trait in their Place plus one extra. The numbers
     * come from {@code tools.traits} in the config. Lichen is Uncommon at stone tier (-1) with Capacity +1.
     */
    private static void biomePickaxes(ItemRegistry items, ToolConfig tools) {
        items.register(RuneItem.tool("lichen_pickaxe", Rarity.UNCOMMON, ToolKind.PICKAXE, "lichen_pickaxe",
                ToolSpec.DEFAULT.withTierOffset(-1).withTrait("lichen_pickaxe", 1,
                        TraitBinding.always(BiomePickaxeTraits.AFFINITY_LUSH_CAVES, tools.traitAffinity()),
                        TraitBinding.always(HeldTraits.GLOW, tools.traitGlowLight()))
                        .described("affinity", tools.traitAffinity())
                        .described("light", tools.traitGlowLight())));
        items.register(RuneItem.tool("fiery_pickaxe", Rarity.RARE, ToolKind.PICKAXE, "fiery_pickaxe",
                ToolSpec.DEFAULT.withTrait("fiery_pickaxe", 0,
                        TraitBinding.always(BiomePickaxeTraits.AFFINITY_NETHER, tools.traitAffinity()),
                        TraitBinding.always("smelt", tools.traitFierySmelt()))
                        .described("affinity", tools.traitAffinity())
                        .described("smelt", tools.traitFierySmelt())));
        items.register(RuneItem.tool("emerald_pickaxe", Rarity.RARE, ToolKind.PICKAXE, "emerald_pickaxe",
                ToolSpec.DEFAULT.withTrait("emerald_pickaxe", 0,
                        TraitBinding.always(BiomePickaxeTraits.AFFINITY_MOUNTAINS, tools.traitAffinity()),
                        TraitBinding.always(BiomePickaxeTraits.MOUNTAIN_MOVE_SPEED, tools.traitMountainMoveSpeed()))
                        .described("affinity", tools.traitAffinity())
                        .described("speed", tools.traitMountainMoveSpeed())));
        items.register(RuneItem.tool("prismarine_pickaxe", Rarity.RARE, ToolKind.PICKAXE, "prismarine_pickaxe",
                ToolSpec.DEFAULT.withTrait("prismarine_pickaxe", 0,
                        TraitBinding.always(BiomePickaxeTraits.AFFINITY_OCEAN, tools.traitAffinity()),
                        TraitBinding.always(HeldTraits.NO_WATER_PENALTY, 1),
                        TraitBinding.always(HeldTraits.NO_AIR_PENALTY, 1))
                        .described("affinity", tools.traitAffinity())));
    }

    /**
     * The Obsidian and Tunneler Pickaxes (docs/jobs/mining.md): Epic, diamond tier. Obsidian is nearly unbreakable
     * (a big Sturdy value) and slow, Capacity +3. Tunneler mines 3x3 (done by {@link TunnelerListener}), is slower
     * and wears faster (every block of the 3x3 costs durability), Capacity -3. Numbers: config
     * {@code traits.obsidian_pickaxe} and {@code traits.tunneler}.
     */
    private static void epicPickaxes(ItemRegistry items, RuneConfig config) {
        double sturdy = config.traitNumber("obsidian_pickaxe", "sturdy_percent", 95);
        double obsidianSlower = config.traitNumber("obsidian_pickaxe", "slower_percent", 20);
        items.register(RuneItem.tool("obsidian_pickaxe", Rarity.EPIC, ToolKind.PICKAXE, "obsidian_pickaxe",
                ToolSpec.DEFAULT.withTrait("obsidian_pickaxe", 3,
                        TraitBinding.always("sturdy", sturdy), TraitBinding.always("haste", -obsidianSlower))
                        .described("sturdy", sturdy)
                        .described("slower", obsidianSlower)));
        double tunnelerSlower = config.traitNumber("tunneler", "slower_percent", 20);
        items.register(RuneItem.tool("tunneler", Rarity.EPIC, ToolKind.PICKAXE, "tunneler",
                ToolSpec.DEFAULT.withTrait("tunneler", -3,
                        TraitBinding.always(TunnelerListener.EFFECT_ID, 1) /* on/off flag */,
                        TraitBinding.always("haste", -tunnelerSlower))
                        .described("slower", tunnelerSlower)));
    }

    /**
     * The Worldpick and Briseroc (docs/jobs/mining.md): Legendary, diamond tier, Capacity 18. Worldpick keeps every
     * extra of its five biome pickaxes, always on: stronger Affinity everywhere, 50% Smelt, Glow, Echo ping, no
     * water or air penalty, move speed. Numbers: config {@code traits.worldpick}. Briseroc keeps the Obsidian Sturdy (not
     * its slowness), has a chance to triple ores, mines faster and repairs itself in total darkness. Numbers: config
     * {@code traits.briseroc}.
     */
    private static void legendaryPickaxes(ItemRegistry items, RuneConfig config) {
        items.register(RuneItem.tool("worldpick", Rarity.LEGENDARY, ToolKind.PICKAXE, "worldpick",
                ToolSpec.DEFAULT.withTrait("worldpick", 0,
                        TraitBinding.always(BiomePickaxeTraits.AFFINITY_EVERYWHERE,
                                config.traitNumber("worldpick", "affinity", 25)),
                        TraitBinding.always("smelt", config.traitNumber("worldpick", "smelt", 50)),
                        TraitBinding.always(HeldTraits.GLOW, config.tools().traitGlowLight()),
                        TraitBinding.always("echo_ping", 1) /* on/off flag, like the Echo Pickaxe */,
                        TraitBinding.always(HeldTraits.NO_WATER_PENALTY, 1),
                        TraitBinding.always(HeldTraits.NO_AIR_PENALTY, 1),
                        TraitBinding.always(BiomePickaxeTraits.EVERYWHERE_MOVE_SPEED,
                                config.traitNumber("worldpick", "move-speed", 10)))
                        .described("affinity", config.traitNumber("worldpick", "affinity", 25))
                        .described("smelt", config.traitNumber("worldpick", "smelt", 50))
                        .described("speed", config.traitNumber("worldpick", "move-speed", 10))));
        double tripled = config.traitNumber("briseroc", "triple-ores", 40);
        double speed = config.traitNumber("briseroc", "speed", 20);
        double sturdy = config.traitNumber("obsidian_pickaxe", "sturdy_percent", 95);
        double repair = config.traitNumber("briseroc", "repair_per_second", 2);
        items.register(RuneItem.tool("briseroc", Rarity.LEGENDARY, ToolKind.PICKAXE, "briseroc",
                ToolSpec.DEFAULT.withTrait("briseroc", 0,
                        TraitBinding.always("sturdy", sturdy),
                        TraitBinding.always(TripleOresListener.ID, tripled),
                        TraitBinding.always("haste", speed),
                        TraitBinding.always(DarknessRepair.ID, repair))
                        .described("sturdy", sturdy)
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
        double radius = config.traitNumber("warden_pickaxe", "radius", 16);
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
                        TraitBinding.always(OrePing.EFFECT_ID, config.traitNumber("worldheart", "ping-radius", 24)),
                        TraitBinding.always(OrePull.EFFECT_ID, config.traitNumber("worldheart", "pull-radius", 16)))
                        .described("ping", config.traitNumber("worldheart", "ping-radius", 24))
                        .described("pull", config.traitNumber("worldheart", "pull-radius", 16))
                        .withParticles(RelicLooks.WORLDHEART)));
    }

    /**
     * The Birch, Spruce, Poplar and Jungle axes (docs/jobs/woodcutting.md). Each has the Affinity Trait of its
     * Place (the value of an Affinity Rune at Rank 1) and one extra. Tier and Capacity follow the Rarity.
     */
    private static void woodcuttingAxes(ItemRegistry items, RuneConfig config) {
        double affinity = config.speedRunes().affinityPerRank();
        double birchSeconds = config.traitNumber(AxeTraits.FELLED_TREE_SPEED, "seconds", 5);
        double climbPercent = config.traitNumber(AxeTraits.CLIMB_SPEED, "percent", 50);
        axe(items, "birch_axe", Rarity.UNCOMMON, Map.of("affinity", affinity, "seconds", birchSeconds),
                TraitBinding.always("affinity_birch_forest", affinity),
                TraitBinding.always(AxeTraits.FELLED_TREE_SPEED, birchSeconds));
        axe(items, "spruce_axe", Rarity.UNCOMMON, Map.of("affinity", affinity),
                TraitBinding.always("affinity_taiga", affinity),
                TraitBinding.always(AxeTraits.POWDER_SNOW_IMMUNITY, 1));
        axe(items, "poplar_axe", Rarity.UNCOMMON, Map.of("affinity", affinity),
                TraitBinding.always("affinity_dappled_forest", affinity),
                TraitBinding.always(AxeTraits.FELLED_TREE_LEAF_FALL, 1));
        axe(items, "jungle_axe", Rarity.RARE, Map.of("affinity", affinity, "climb", climbPercent),
                TraitBinding.always("affinity_jungle", affinity),
                TraitBinding.always(AxeTraits.CLIMB_SPEED, climbPercent));
        essenceAxes(items, config, affinity);
        harvestAxes(items, config);
        sturdyLine(items, config);
    }

    /**
     * Heartwood, Yggdrasil and Elder Axe (docs/jobs/woodcutting.md). Heartwood: Epic, diamond tier, Capacity 14 +3,
     * nearly unbreakable (a big Sturdy) and slow. Yggdrasil (mirrors Worldpick): Legendary, Capacity 18, Affinity
     * everywhere and the extras of its 5 axes. Elder Axe (mirrors Briseroc): Legendary, Capacity 18, the Heartwood
     * Sturdy without its slowness, triple logs, faster, self-repair under leaves (see LeafRepairListener). Numbers:
     * config {@code traits.heartwood_axe}, {@code traits.yggdrasil}, {@code traits.elder_axe}.
     */
    private static void sturdyLine(ItemRegistry items, RuneConfig config) {
        double sturdy = config.traitNumber("heartwood_axe", "sturdy_percent", 95);
        double slower = config.traitNumber("heartwood_axe", "slower_percent", 20);
        int heartwoodCapacity = (int) config.traitNumber("heartwood_axe", "capacity_bonus", 3);
        items.register(RuneItem.tool("heartwood_axe", Rarity.EPIC, ToolKind.AXE, "heartwood_axe",
                ToolSpec.DEFAULT.withTrait("heartwood_axe", heartwoodCapacity,
                        TraitBinding.always("sturdy", sturdy), TraitBinding.always("haste", -slower))
                        .described("sturdy", sturdy)
                        .described("slower", slower)));

        // Yggdrasil mirrors Worldpick: Affinity everywhere (always on) and every extra of the 5 axes it consumes.
        axe(items, "yggdrasil", Rarity.LEGENDARY,
                Map.of("affinity", config.traitNumber("yggdrasil", "affinity", 25)),
                TraitBinding.always(BiomePickaxeTraits.AFFINITY_EVERYWHERE,
                        config.traitNumber("yggdrasil", "affinity", 25)),
                TraitBinding.always(AxeTraits.CLIMB_SPEED, config.traitNumber(AxeTraits.CLIMB_SPEED, "percent", 50)),
                TraitBinding.always(AxeTraits.FELLED_TREE_REGENERATION,
                        config.traitNumber(AxeTraits.FELLED_TREE_REGENERATION, "seconds", 6)),
                TraitBinding.always(AxeTraits.STEM_FIRE_RESISTANCE,
                        config.traitNumber(AxeTraits.STEM_FIRE_RESISTANCE, "seconds", 8)),
                TraitBinding.always(AxeTraits.END_SLOW_FALLING, 1),
                TraitBinding.always(AxeTraits.SHULKER_IMMUNITY, 1),
                TraitBinding.always(AxeTraits.POWDER_SNOW_IMMUNITY, 1));

        // Elder Axe mirrors Briseroc: the Heartwood Sturdy (not its slowness), triple logs, faster, self-repair.
        axe(items, "elder_axe", Rarity.LEGENDARY,
                Map.of(
                        "sturdy", sturdy,
                        "triple", config.traitNumber("elder_axe", "triple_log_percent", 40),
                        "speed", config.traitNumber("elder_axe", "speed", 20)),
                TraitBinding.always("sturdy", sturdy),
                TraitBinding.always(TripleLogsListener.ID, config.traitNumber("elder_axe", "triple_log_percent", 40)),
                TraitBinding.always("haste", config.traitNumber("elder_axe", "speed", 20)),
                TraitBinding.always(AxeTraits.LEAF_SELF_REPAIR,
                        config.traitNumber("elder_axe", "repair_per_second", 2)));
    }

    /**
     * The harvest line (docs/jobs/woodcutting.md): Orchard (more apples and saplings), Golden Bough (golden
     * apples from oak leaves) and Verdant (replants a sapling). Numbers in config
     * ({@code traits.orchard_axe}, {@code traits.golden_bough}). Tier and Capacity follow the Rarity.
     */
    private static void harvestAxes(ItemRegistry items, RuneConfig config) {
        double orchard = config.traitNumber("orchard_axe", "orchard_percent", 1000);
        double golden = config.traitNumber("golden_bough", "golden_apple_percent", 5);
        double enchanted = config.traitNumber("golden_bough", "enchanted_golden_apple_percent", 0.1);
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
                Map.of("radius", config.traitNumber(RelicTraits.TIMBERFALL, "magnet_radius", 32)),
                RelicLooks.TIMBERFALL,
                TraitBinding.always(
                        RelicTraits.TIMBERFALL, config.traitNumber(RelicTraits.TIMBERFALL, "max_blocks", 512)),
                TraitBinding.always(MagnetListener.ID, config.traitNumber(RelicTraits.TIMBERFALL, "magnet_radius", 32)));
        axe(items, "evokers_hatchet", Rarity.LEGENDARY,
                Map.of(
                        "range", config.traitNumber("evokers_hatchet", "range", 12),
                        "cooldown", config.traitNumber("evokers_hatchet", "cooldown_seconds", 8)),
                RelicLooks.EVOKERS_HATCHET,
                TraitBinding.always(RelicTraits.FANG_LINE, 1));
        axe(items, "creaking_axe", Rarity.LEGENDARY,
                Map.of("radius", config.traitNumber("freeze_gazers", "radius", 24)),
                RelicLooks.CREAKING_AXE,
                TraitBinding.always(RelicTraits.FREEZE_GAZERS, 1));
        axe(items, "motherroot", Rarity.LEGENDARY, Map.of(), RelicLooks.MOTHERROOT,
                TraitBinding.always(RelicTraits.REGROW, 1));

        // Fused Relics (docs/jobs/woodcutting.md): Legendary, no Blueprint, made from two Relics.
        // Worldfeller: a wave of fangs fells every tree in a cone; the drops go straight to the inventory.
        axe(items, "worldfeller", Rarity.LEGENDARY,
                Map.of(
                        "range", config.traitNumber("worldfeller", "range", 16),
                        "cooldown", config.traitNumber("worldfeller", "cooldown_seconds", 12)),
                RelicLooks.WORLDFELLER,
                TraitBinding.always(RelicTraits.FANG_WAVE, 1),
                TraitBinding.always(MagnetListener.ID, config.traitNumber("worldfeller", "magnet_radius", 32)));
        // Grovewarden: forest regeneration and resistance, frozen gazers, instant regrowth.
        axe(items, "grovewarden", Rarity.LEGENDARY,
                Map.of(
                        "regeneration", config.traitNumber("forest_guard", "regeneration_level", 2),
                        "resistance", config.traitNumber("forest_guard", "resistance_level", 1)),
                RelicLooks.GROVEWARDEN,
                TraitBinding.always(RelicTraits.FOREST_GUARD, 1),
                TraitBinding.always(RelicTraits.FREEZE_GAZERS, 1),
                TraitBinding.always(RelicTraits.REGROW, 1));
    }

    /**
     * The Essence axes (docs/jobs/woodcutting.md). Crimson, Warped, Acacia and Cherry: all Rare. Mangrove: Rare, diamond tier, Capacity
     * 10. Pale Oak: Rare, iron tier (-1), Capacity 10 +2. Chorus: Epic, diamond tier, Capacity 14. Numbers are in
     * config ({@code traits.pale_oak_axe}, {@code traits.chorus_axe}).
     */
    private static void essenceAxes(ItemRegistry items, RuneConfig config, double affinity) {
        axe(items, "mangrove_axe", Rarity.RARE, Map.of("affinity", affinity),
                TraitBinding.always("affinity_swamp", affinity),
                TraitBinding.always(HeldTraits.WATER_STRIDE, 1),
                TraitBinding.always(HeldTraits.NO_WATER_PENALTY, 1));
        double daylightSlower = config.traitNumber("pale_oak_axe", "daylight_slower_percent", 20);
        int paleCapacity = (int) config.traitNumber("pale_oak_axe", "capacity-modifier", 2);
        items.register(RuneItem.tool("pale_oak_axe", Rarity.RARE, ToolKind.AXE, "pale_oak_axe",
                ToolSpec.DEFAULT.withTierOffset(-1).withTrait("pale_oak_axe", paleCapacity,
                        TraitBinding.always("affinity_pale_garden", affinity),
                        TraitBinding.always(AxeTraits.PALE_NIGHT_VISION, 1),
                        TraitBinding.always(AxeTraits.CREAKING_LOSE_TRACK, 1),
                        TraitBinding.always(AxeTraits.DAYLIGHT_SLOWER, -daylightSlower))
                        .described("affinity", affinity)
                        .described("slower", daylightSlower)));
        axe(items, "chorus_axe", Rarity.EPIC, Map.of("affinity", affinity),
                TraitBinding.always("affinity_end", affinity),
                TraitBinding.always(AxeTraits.END_SLOW_FALLING, 1),
                TraitBinding.always(AxeTraits.SHULKER_IMMUNITY, 1));
        axe(items, "crimson_axe", Rarity.RARE,
                Map.of(
                        "affinity", affinity,
                        "seconds", config.traitNumber(AxeTraits.STEM_FIRE_RESISTANCE, "seconds", 8)),
                TraitBinding.always("affinity_crimson_forest", affinity),
                TraitBinding.always(
                        AxeTraits.STEM_FIRE_RESISTANCE,
                        config.traitNumber(AxeTraits.STEM_FIRE_RESISTANCE, "seconds", 8)));
        axe(items, "warped_axe", Rarity.RARE, Map.of("affinity", affinity),
                TraitBinding.always("affinity_warped_forest", affinity),
                TraitBinding.always(AxeTraits.ENDERMEN_NEUTRAL, 1));
        axe(items, "acacia_axe", Rarity.RARE,
                Map.of(
                        "affinity", affinity,
                        "percent", config.traitNumber(AxeTraits.SUN_RAIN_SPEED, "percent", 20)),
                TraitBinding.always("affinity_savanna", affinity),
                TraitBinding.always(
                        AxeTraits.SUN_RAIN_SPEED, config.traitNumber(AxeTraits.SUN_RAIN_SPEED, "percent", 20)));
        axe(items, "cherry_axe", Rarity.RARE,
                Map.of(
                        "affinity", affinity,
                        "seconds", config.traitNumber(AxeTraits.FELLED_TREE_REGENERATION, "seconds", 6)),
                TraitBinding.always("affinity_cherry_grove", affinity),
                TraitBinding.always(
                        AxeTraits.FELLED_TREE_REGENERATION,
                        config.traitNumber(AxeTraits.FELLED_TREE_REGENERATION, "seconds", 6)));
    }

    /**
     * The Flint, Coal and Ironbound Pickaxes (docs/jobs/mining.md). Numbers are in config
     * ({@code traits.flint_pickaxe}, {@code traits.coal_pickaxe}, {@code traits.ironbound_pickaxe}).
     */
    private static void startPickaxes(ItemRegistry items, RuneConfig config) {
        // Flint: Common, stone tier, Capacity 3. Fortune, mines slower.
        double fortune = config.traitNumber("flint_pickaxe", "fortune", 15);
        double slower = config.traitNumber("flint_pickaxe", "slower_percent", 10);
        items.register(RuneItem.tool("flint_pickaxe", Rarity.COMMON, ToolKind.PICKAXE, "flint_pickaxe",
                ToolSpec.DEFAULT.withTrait("flint_pickaxe", 0,
                        TraitBinding.always("fortune", fortune), TraitBinding.always("haste", -slower))
                        .described("fortune", fortune)
                        .described("slower", slower)));
        // Coal: Common, stone tier, Capacity 3 -1. Mines faster, lower durability.
        double faster = config.traitNumber("coal_pickaxe", "faster_percent", 15);
        int coalDurability = (int) config.traitNumber("coal_pickaxe", "durability", 100);
        items.register(RuneItem.tool("coal_pickaxe", Rarity.COMMON, ToolKind.PICKAXE, "coal_pickaxe",
                withDurability(ToolSpec.DEFAULT.withTrait("coal_pickaxe", -1, TraitBinding.always("haste", faster))
                                .described("faster", faster)
                                .described("durability", coalDurability),
                        coalDurability)));
        // Ironbound: Uncommon, iron tier, Capacity 6 +2. Plain, very durable.
        int ironboundDurability = (int) config.traitNumber("ironbound_pickaxe", "durability", 500);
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
        double radius = config.traitNumber("magnetite_pickaxe", "radius", 4);
        items.register(RuneItem.tool("magnetite_pickaxe", Rarity.UNCOMMON, ToolKind.PICKAXE, "magnetite_pickaxe",
                ToolSpec.DEFAULT.withTrait("magnetite_pickaxe", 0, TraitBinding.always(MagnetListener.ID, radius))
                        .described("radius", radius)));
        // Geode: Rare, diamond tier, Capacity 10. Chance for bonus gems.
        double gems = config.traitNumber("geode_pickaxe", "bonus_gem_percent", 15);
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
        double fortune = config.traitNumber("flint_hatchet", "fortune", 15);
        double slower = config.traitNumber("flint_hatchet", "slower_percent", 10);
        items.register(RuneItem.tool("flint_hatchet", Rarity.COMMON, ToolKind.AXE, "flint_hatchet",
                ToolSpec.DEFAULT.withTrait("flint_hatchet", 0,
                        TraitBinding.always("fortune", fortune), TraitBinding.always("haste", -slower))
                        .described("fortune", fortune)
                        .described("slower", slower)));
        // Stone Hatchet: Common, stone tier, Capacity 3 -1. Faster, less durable.
        double faster = config.traitNumber("stone_hatchet", "faster_percent", 15);
        int stoneDurability = (int) config.traitNumber("stone_hatchet", "durability", 100);
        items.register(RuneItem.tool("stone_hatchet", Rarity.COMMON, ToolKind.AXE, "stone_hatchet",
                withDurability(ToolSpec.DEFAULT.withTrait("stone_hatchet", -1, TraitBinding.always("haste", faster))
                                .described("faster", faster)
                                .described("durability", stoneDurability),
                        stoneDurability)));
        // Woodsman's Axe: Uncommon, iron tier, Capacity 6 +2. Plain, very durable.
        int woodsmanDurability = (int) config.traitNumber("woodsmans_axe", "durability", 500);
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
        double fortune = config.traitNumber("flint_spade", "fortune", 15);
        double slower = config.traitNumber("flint_spade", "slower_percent", 10);
        items.register(RuneItem.tool("flint_spade", Rarity.COMMON, ToolKind.SHOVEL, "flint_spade",
                ToolSpec.DEFAULT.withTrait("flint_spade", 0,
                        TraitBinding.always("fortune", fortune), TraitBinding.always("haste", -slower))
                        .described("fortune", fortune)
                        .described("slower", slower)));
        double faster = config.traitNumber("stone_spade", "faster_percent", 15);
        int durability = (int) config.traitNumber("stone_spade", "durability", 100);
        items.register(RuneItem.tool("stone_spade", Rarity.COMMON, ToolKind.SHOVEL, "stone_spade",
                withDurability(ToolSpec.DEFAULT.withTrait("stone_spade", -1, TraitBinding.always("haste", faster))
                                .described("faster", faster)
                                .described("durability", durability),
                        durability)));
        // Ironbound Shovel: Uncommon, iron tier, Capacity 6 +2. Plain, very durable.
        int ironboundDurability = (int) config.traitNumber("ironbound_shovel", "durability", 500);
        items.register(RuneItem.tool("ironbound_shovel", Rarity.UNCOMMON, ToolKind.SHOVEL, "ironbound_shovel",
                withDurability(ToolSpec.DEFAULT.withTrait("ironbound_shovel", 2)
                        .described("durability", ironboundDurability), ironboundDurability)));
        // Sapper's Shovel: Epic, diamond tier, Capacity 14 +3. Nearly unbreakable (Sturdy) and slow (negative haste).
        double sapperSturdy = config.traitNumber("sappers_shovel", "sturdy_percent", 95);
        double sapperSlower = config.traitNumber("sappers_shovel", "slower_percent", 20);
        int sapperCapacity = (int) config.traitNumber("sappers_shovel", "capacity_bonus", 3);
        items.register(RuneItem.tool("sappers_shovel", Rarity.EPIC, ToolKind.SHOVEL, "sappers_shovel",
                ToolSpec.DEFAULT.withTrait("sappers_shovel", sapperCapacity,
                        TraitBinding.always("sturdy", sapperSturdy), TraitBinding.always("haste", -sapperSlower))
                        .described("sturdy", sapperSturdy)
                        .described("slower", sapperSlower)));
    }

    /**
     * The first hoes (docs/jobs/farming.md), same shape as the first shovels. Flint Hoe: Common, stone tier,
     * Capacity 3, chance of +1 drop (Fortune), mines slower. Stone Hoe: Capacity 3 -1, faster, less durable.
     * Numbers: config traits.flint_hoe and traits.stone_hoe.
     */
    private static void startHoes(ItemRegistry items, RuneConfig config) {
        double fortune = config.traitNumber("flint_hoe", "fortune", 15);
        double slower = config.traitNumber("flint_hoe", "slower_percent", 10);
        items.register(RuneItem.tool("flint_hoe", Rarity.COMMON, ToolKind.HOE, "flint_hoe",
                ToolSpec.DEFAULT.withTrait("flint_hoe", 0,
                        TraitBinding.always("fortune", fortune), TraitBinding.always("haste", -slower))
                        .described("fortune", fortune)
                        .described("slower", slower)));
        double faster = config.traitNumber("stone_hoe", "faster_percent", 15);
        int durability = (int) config.traitNumber("stone_hoe", "durability", 100);
        items.register(RuneItem.tool("stone_hoe", Rarity.COMMON, ToolKind.HOE, "stone_hoe",
                withDurability(ToolSpec.DEFAULT.withTrait("stone_hoe", -1, TraitBinding.always("haste", faster))
                                .described("faster", faster)
                                .described("durability", durability),
                        durability)));
        // Farmer's Hoe: Uncommon, iron tier, Capacity 6 +2. Plain, very durable.
        int farmersCapacity = (int) config.traitNumber("farmers_hoe", "capacity", 2);
        int farmersDurability = (int) config.traitNumber("farmers_hoe", "durability", 500);
        items.register(RuneItem.tool("farmers_hoe", Rarity.UNCOMMON, ToolKind.HOE, "farmers_hoe",
                withDurability(ToolSpec.DEFAULT.withTrait("farmers_hoe", farmersCapacity)
                        .described("durability", farmersDurability), farmersDurability)));
        // Cornucopia Hoe: Rare, diamond tier, Capacity 10. Grown pumpkins and melons drop extra.
        double gourds = config.traitNumber("cornucopia_hoe", "extra_percent", 50);
        items.register(RuneItem.tool("cornucopia_hoe", Rarity.RARE, ToolKind.HOE, "cornucopia_hoe",
                ToolSpec.DEFAULT.withTrait("cornucopia_hoe", 0,
                        TraitBinding.always(BountifulGourdsListener.ID, gourds))
                        .described("extra", gourds)));
        // Horn of Plenty (Blueprint, Farming 22): Legendary, diamond tier, Capacity 18. Keeps the Cornucopia extras,
        // adds Sturdy (no slowness), a chance to double a harvest and speed on hoe blocks and slow crops.
        double hornSturdy = config.traitNumber("horn_of_plenty", "sturdy_percent", 95);
        double hornDouble = config.traitNumber("horn_of_plenty", "double_percent", 20);
        double hornSpeed = config.traitNumber("horn_of_plenty", "speed", 20);
        items.register(RuneItem.tool("horn_of_plenty", Rarity.LEGENDARY, ToolKind.HOE, "horn_of_plenty",
                ToolSpec.DEFAULT.withTrait("horn_of_plenty", 0,
                        TraitBinding.always("sturdy", hornSturdy),
                        TraitBinding.always(BountifulGourdsListener.ID, gourds),
                        TraitBinding.always(DoubleHarvestListener.ID, hornDouble),
                        TraitBinding.always("haste", hornSpeed))
                        .described("sturdy", hornSturdy)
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
        double radius = config.traitNumber("tidecarver", "radius", 2);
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

    /**
     * The Common and Uncommon Mining armor (docs/jobs/mining.md). Stats follow the Rarity. The Trait ids name
     * the effect each slot gets, scaled by depth; the effects are not built yet. Each piece
     * uses its own icon (textures v3).
     */
    private static void miningArmor(ItemRegistry registry, ArmorConfig armorConfig) {
        MiningPieces items = new MiningPieces(registry, armorConfig);
        armor(items, "miners_helmet", Rarity.COMMON, ArmorKind.HELMET, "mining_light_radius");
        armor(items, "miners_vest", Rarity.COMMON, ArmorKind.CHESTPLATE, "mining_damage_reduction");
        armor(items, "miners_trousers", Rarity.COMMON, ArmorKind.LEGGINGS, "mining_sneak_speed");
        armor(items, "miners_boots", Rarity.COMMON, ArmorKind.BOOTS, "mining_fall_reduction");
        armor(items, "cavers_helmet", Rarity.UNCOMMON, ArmorKind.HELMET, "mining_light_radius");
        armor(items, "reinforced_chestplate", Rarity.UNCOMMON, ArmorKind.CHESTPLATE, "mining_damage_reduction");
        armor(items, "cavers_leggings", Rarity.UNCOMMON, ArmorKind.LEGGINGS, "mining_sneak_speed");
        armor(items, "cavers_boots", Rarity.UNCOMMON, ArmorKind.BOOTS, "mining_fall_reduction");
        armor(items, "drillers_helm", Rarity.RARE, ArmorKind.HELMET, "mining_light_radius");
        armor(items, "drillers_cuirass", Rarity.RARE, ArmorKind.CHESTPLATE, "mining_damage_reduction");
        armor(items, "drillers_leggings", Rarity.RARE, ArmorKind.LEGGINGS, "mining_sneak_speed");
        armor(items, "drillers_boots", Rarity.RARE, ArmorKind.BOOTS, "mining_fall_reduction");
        armor(items, "abyssal_helm", Rarity.EPIC, ArmorKind.HELMET, "mining_light_radius");
        armor(items, "abyssal_cuirass", Rarity.EPIC, ArmorKind.CHESTPLATE, "mining_damage_reduction");
        armor(items, "abyssal_leggings", Rarity.EPIC, ArmorKind.LEGGINGS, "mining_sneak_speed");
        armor(items, "abyssal_boots", Rarity.EPIC, ArmorKind.BOOTS, "mining_fall_reduction");
        // Legendary: crafted with a Blueprint (CoreBlueprintsModule), no Job Level.
        armor(items, "crown_of_the_depths", Rarity.LEGENDARY, ArmorKind.HELMET, "mining_light_radius");
        armor(items, "heart_of_the_mountain", Rarity.LEGENDARY, ArmorKind.CHESTPLATE, "mining_damage_reduction");
        armor(items, "roots_of_the_world", Rarity.LEGENDARY, ArmorKind.LEGGINGS, "mining_sneak_speed");
        armor(items, "step_of_the_chasm", Rarity.LEGENDARY, ArmorKind.BOOTS, "mining_fall_reduction");
    }

    /** The registry and the depth line (config {@code armor.depth}) that the Mining armor Trait descriptions show. */
    private record MiningPieces(ItemRegistry registry, ArmorConfig config) {}

    private static void armor(MiningPieces items, String id, Rarity rarity, ArmorKind kind, String trait) {
        // The worn layer is one per set: rune:<job>_<rarity>. All armor here is Mining.
        String equipment = "rune:mining_" + rarity.name().toLowerCase(java.util.Locale.ROOT);
        items.registry().register(RuneItem.armor(
                id,
                rarity,
                id,
                new ArmorSpec(kind, null, null, null, null, null, trait)
                        .withEquipment(equipment)
                        .described("top", items.config().depthTopY())
                        .described("bottom", items.config().depthBottomY())));
    }

    private static void component(ItemRegistry items, String id, Rarity rarity) {
        items.register(new RuneItem(id, rarity, Material.PAPER, id));
    }
}

package com.alfgoto.rune.gameplay.caches;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.gameplay.crafting.RankUp;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.items.ArmorKind;
import com.alfgoto.rune.gameplay.items.ArmorSpec;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.items.ToolKind;
import com.alfgoto.rune.gameplay.items.ToolSpec;
import com.alfgoto.rune.gameplay.quests.TierDraw;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.gameplay.rewards.LootRoller;
import com.alfgoto.rune.gameplay.rewards.LootTable;
import com.alfgoto.rune.gameplay.rewards.LootTableRegistry;
import com.alfgoto.rune.gameplay.rewards.RollContext;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.RuneReward;
import com.alfgoto.rune.gameplay.runes.Transmutation;
import com.alfgoto.rune.text.Rarity;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The Cursed tier and the Cursed Cache (docs/cursed-runes/tier-and-cache.md). */
class CursedCacheTest {

    private static final UUID NOBODY = new UUID(0, 0);

    private final List<BlockPopulator> populators = new ArrayList<>();
    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private RuneRegistry runes;
    private Caches caches;
    private LootRoller roller;
    private LootTableRegistry tables;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        server.addWorld(new WorldMock() {
            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        });
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        runes = plugin.context().get(RuneRegistry.class);
        caches = plugin.context().get(Caches.class);
        roller = plugin.context().get(LootRoller.class);
        tables = plugin.context().get(LootTableRegistry.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private LootTable table(String id) {
        return tables.registry().get(id);
    }

    private static Rune rune(String id, Rarity rarity) {
        return new Rune(
                new RuneItem(id, rarity, Material.PAPER, "test_rune"),
                Effect.named(id).with(1, 1, 2),
                Set.of(Fit.PLAYER));
    }

    private List<ItemStack> runeStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack stack : player.getInventory().getStorageContents()) {
            if (stack != null && runes.of(stack).isPresent()) {
                out.add(stack);
            }
        }
        return out;
    }

    @Test
    void aCursedCacheGivesExactlyOneCursedRuneAtRankOne() {
        runes.register(rune("real_cursed", Rarity.CURSED));
        caches.setReel((who, rarity, drops, finish) -> finish.run());
        for (int i = 0; i < 20; i++) {
            player.getInventory().clear();
            ItemStack cache = caches.create(Rarity.CURSED, "mining");
            assertTrue(caches.jobOf(cache).isEmpty(), "a Cursed Cache has no Job");
            assertTrue(caches.open(player, cache));
            List<ItemStack> given = runeStacks();
            assertEquals(1, given.size());
            assertEquals(1, given.getFirst().getAmount());
            assertEquals(Rarity.CURSED, runes.of(given.getFirst()).orElseThrow().rarity());
            assertEquals(1, runes.rankOf(given.getFirst()));
        }
    }

    @Test
    void aCursedSourceRollsOnce() {
        runes.register(rune("real_cursed", Rarity.CURSED));
        RollContext context = RollContext.of(NOBODY, Rarity.CURSED);
        assertEquals(1, roller.rolls(context));
        assertEquals(1, roller.roll(table(Caches.CURSED_TABLE), context, new Random(1)).size());
    }

    @Test
    void aCursedCacheStaysSealedWhileNoCursedRuneExists() {
        caches.setReel((who, rarity, drops, finish) -> {
            throw new AssertionError("no reel for a sealed Cache");
        });
        runes.register(rune("test_hidden_cursed", Rarity.CURSED));
        assertTrue(runes.cursed().isEmpty(), "a test Rune never comes from loot");
        ItemStack cache = caches.create(Rarity.CURSED, null);
        assertFalse(caches.open(player, cache));
        assertEquals(1, cache.getAmount());
        assertTrue(runeStacks().isEmpty());
        assertNotNull(player.nextComponentMessage(), "the player is told why");
    }

    @Test
    void aCursedRuneIsNeverObtainableOutsideItsCache() {
        Rune real = runes.register(rune("real_cursed", Rarity.CURSED));
        assertFalse(runes.obtainable().contains(real));
        assertTrue(runes.obtainable().stream().noneMatch(r -> r.rarity().isCursed()));
        assertThrows(
                IllegalArgumentException.class, () -> new RuneReward(runes, plugin.context().config(), Rarity.CURSED));
    }

    @Test
    void normalCachesAndQuestTiersNeverGiveACursedRune() {
        runes.register(rune("real_cursed", Rarity.CURSED));
        Random random = new Random(5);
        for (Rarity rarity : Rarity.normal()) {
            for (RollContext context : List.of(
                    RollContext.of(NOBODY, rarity).withLuck(100), RollContext.quest(NOBODY, rarity, "mining"))) {
                for (int i = 0; i < 300; i++) {
                    for (Drop drop : roller.roll(table(Caches.TABLE), context, random)) {
                        assertTrue(drop.rarity() != Rarity.CURSED, rarity.name());
                    }
                }
            }
            assertTrue(roller.roll(table(Caches.CURSED_TABLE), RollContext.of(NOBODY, rarity), random).isEmpty());
        }
    }

    @Test
    void theFishingTableHasNoCursedEntry() {
        tables.registry().all().stream()
                .filter(t -> !t.id().equals(Caches.CURSED_TABLE))
                .forEach(t -> assertTrue(
                        t.entries().stream().noneMatch(e -> e.rarity().isCursed()), t.id()));
    }

    @Test
    void cursedRunesCannotBeTransmuted() {
        List<Transmutation.Entry> cursed = Stream.of("a", "b", "c", "d")
                .map(id -> Transmutation.Entry.of(rune(id, Rarity.CURSED)))
                .toList();
        List<Transmutation.Input> inputs =
                cursed.subList(0, 3).stream().map(e -> new Transmutation.Input(e, 1)).toList();
        assertFalse(Transmutation.isValid(inputs));
        assertTrue(Transmutation.transmute(inputs, cursed, new Random(1)).isEmpty());
    }

    @Test
    void capacityCostIsTwoAtEveryRankAndCannotBeOverridden() {
        Rune cursed = runes.register(rune("real_cursed", Rarity.CURSED));
        assertEquals(2, runes.capacityCost(cursed, 1));
        assertEquals(2, runes.capacityCost(cursed, 2));
        assertEquals(2, runes.capacityCost(cursed, 50));
        assertThrows(IllegalStateException.class, () -> cursed.withCapacityCost(1));
    }

    @Test
    void threeCursedRunesRankUp() {
        Rune cursed = runes.register(rune("real_cursed", Rarity.CURSED));
        RankUp rankUp = new RankUp(runes);
        ItemStack one = runes.create(cursed, 1);
        RankUp.Plan plan = rankUp.plan(one, one.clone(), one.clone());
        assertTrue(plan.valid());
        assertEquals(2, runes.rankOf(rankUp.result(plan)));
    }

    @Test
    void gearAndQuestsAreNeverCursed() {
        assertThrows(
                IllegalArgumentException.class,
                () -> RuneItem.tool("x", Rarity.CURSED, ToolKind.PICKAXE, "test_rune", ToolSpec.DEFAULT));
        assertThrows(
                IllegalArgumentException.class,
                () -> RuneItem.armor("x", Rarity.CURSED, "test_rune", ArmorSpec.of(ArmorKind.HELMET)));
        assertTrue(plugin.context().get(ItemRegistry.class).all().stream()
                .filter(item -> item.rarity().isCursed())
                .allMatch(item -> item.toolSpec().isEmpty() && item.armorSpec().isEmpty()));
        TierDraw draw = new TierDraw(plugin.context().config());
        Random random = new Random(3);
        for (int level = 0; level < 200; level++) {
            assertTrue(Rarity.normal().contains(draw.draw(level, random)));
        }
    }

    @Test
    void cursedIsOutsideTheFiveRaritiesAndTheirConfigListsStillLoad() {
        assertEquals(5, Rarity.normal().size());
        assertNull(Rarity.fromId("cursed"));
        assertNotNull(Rarity.fromIdOrCursed("cursed"));
        RuneConfig config = RuneConfig.defaults();
        assertEquals(5, config.runeCostBase().size());
        assertEquals(5, config.rewardsRarityBoost().size());
        assertEquals(5, config.rewardsRollsByRarity().size());
        assertEquals(5, config.questTierMultipliers().size());
        assertEquals(2, config.runeCostCursed());
    }

    /**
     * {@code Rarity.values()} also holds Cursed: only Rarity itself, finding a Cache item and the completion of
     * {@code /rune give cache} may use it. Everything else uses {@code Rarity.normal()}.
     */
    @Test
    void noOtherCodeListsRaritiesWithCursed() throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            List<String> using = files.filter(f -> f.toString().endsWith(".java"))
                    .filter(f -> {
                        try {
                            String code = Files.readString(f);
                            return code.contains("Rarity.values()") || code.contains("EnumSet.allOf(Rarity");
                        } catch (IOException e) {
                            throw new java.io.UncheckedIOException(e);
                        }
                    })
                    .map(f -> f.getFileName().toString())
                    .filter(name -> !name.equals("Rarity.java"))
                    .sorted()
                    .toList();
            assertEquals(List.of("Caches.java", "GiveCacheVariant.java"), using);
        }
    }
}

package com.alfgoto.rune.content.rewards;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.finds.FindRegistry;
import com.alfgoto.rune.gameplay.fishing.FishingCatchEvent;
import com.alfgoto.rune.gameplay.fishing.FishingLoot;
import com.alfgoto.rune.gameplay.fishing.SizedFish;
import com.alfgoto.rune.gameplay.fishing.SpotFamily;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Item;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** The fishing loot table (docs/jobs/fishing.md, "Loot"). */
class FishingLootTest {

    private static final Set<Material> JUNK = Set.of(Material.STICK, Material.BONE, Material.STRING, Material.BOWL);
    private static final Set<String> OCEAN_FISH =
            Set.of("cod", "salmon", "pufferfish", "tropical_fish", "tuna", "flying_fish", "sailfish");
    private static final Set<String> CAVE_FISH =
            Set.of("cod", "salmon", "pufferfish", "tropical_fish", "glowfin", "crystal_blindfish", "mosscarp");
    private static final Set<String> NETHER_FISH = Set.of("magma_fish", "ghostray", "bone_pike");
    private static final int ROLLS = 50_000;

    private ServerMock server;
    private PlayerMock player;
    private WorldMock world;
    private RunePlugin plugin;
    private FishingLoot loot;
    private ItemRegistry items;
    private RuneRegistry runes;
    private SizedFish sizedFish;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        loot = plugin.context().get(FishingLoot.class);
        items = plugin.context().get(ItemRegistry.class);
        runes = plugin.context().get(RuneRegistry.class);
        sizedFish = plugin.context().get(SizedFish.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** One catch of each roll, as item stacks. */
    private List<ItemStack> catches(int count, double luck) {
        Random random = new Random(42);
        UUID player = UUID.randomUUID();
        List<ItemStack> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            out.add(loot.roll(player, SpotFamily.OCEAN, luck, random).orElseThrow().icon());
        }
        return out;
    }

    private String kind(ItemStack stack) {
        if (runes.of(stack).isPresent()) {
            return "runes";
        }
        String id = items.of(stack).map(RuneItem::id).orElse(null);
        if (id != null && plugin.context().get(FindRegistry.class).isFind(id)) {
            return "finds";
        }
        if (FishingLootContentModule.OLD_BOOT.equals(id) || (id == null && JUNK.contains(stack.getType()))) {
            return "junk";
        }
        return id != null && sizedFish.of(id).isPresent() ? "fish" : "useful";
    }

    private Map<String, Double> shares(List<ItemStack> catches) {
        return catches.stream()
                .collect(Collectors.groupingBy(
                        this::kind, Collectors.summingDouble(stack -> 100.0 / catches.size())));
    }

    @Test
    void everyKindComesAtItsOddsAndTheMissingOnesShareTheirPart() {
        Map<String, Double> shares = shares(catches(ROLLS, 0));
        // 70 / 13 / 10 / 4 / 2 out of 99: rod Blueprints (1) have no entry.
        assertEquals(70 / 0.99, shares.get("fish"), 0.5);
        assertEquals(13 / 0.99, shares.get("useful"), 0.5);
        assertEquals(10 / 0.99, shares.get("runes"), 0.5);
        assertEquals(4 / 0.99, shares.get("junk"), 0.5);
        assertEquals(2 / 0.99, shares.get("finds"), 0.3);
    }

    /** Every fish among many catches in this family: kinds of sized fish and lava fish ids. */
    private Set<String> fishOf(SpotFamily family) {
        Random random = new Random(11);
        Set<String> fish = new HashSet<>();
        for (int i = 0; i < 20_000; i++) {
            ItemStack stack = loot.roll(player.getUniqueId(), family, 0, random).orElseThrow().icon();
            String id = items.of(stack).map(RuneItem::id).orElse(null);
            if (id == null) {
                continue;
            }
            sizedFish.of(id).ifPresent(found -> fish.add(found.kind()));
            if (NETHER_FISH.contains(id)) {
                fish.add(id);
            }
        }
        return fish;
    }

    @Test
    void lavaOnlyGivesLavaFishAndWaterNeverDoes() {
        assertEquals(NETHER_FISH, fishOf(SpotFamily.NETHER));
        assertEquals(OCEAN_FISH, fishOf(SpotFamily.OCEAN));
        assertEquals(CAVE_FISH, fishOf(SpotFamily.CAVE));
    }

    @Test
    void usefulItemsAndTheOldBootAllCome() {
        Set<String> seen = catches(ROLLS, 0).stream()
                .map(stack -> items.of(stack).map(RuneItem::id).orElse(stack.getType().name()))
                .collect(Collectors.toSet());
        assertTrue(seen.containsAll(Set.of(
                "NAUTILUS_SHELL", "NAME_TAG", "SADDLE", "PRISMARINE_SHARD", "AMETHYST_SHARD", "GOLD_INGOT",
                "DIAMOND", "repair_kit", FishingLootContentModule.OLD_BOOT)), seen.toString());
    }

    @Test
    void everyObtainableRuneCanBeFishedAtRankOneAndNoTestRune() {
        Set<String> seen = new HashSet<>();
        Set<String> jobs = new HashSet<>();
        // A lot of luck, so that the rare Rarities come often enough to see each Rune.
        for (ItemStack stack : catches(4 * ROLLS, 10)) {
            runes.of(stack).ifPresent(rune -> {
                assertEquals(1, runes.rankOf(stack));
                seen.add(rune.id());
                rune.job().ifPresent(job -> jobs.add(job.id()));
            });
        }
        assertEquals(runes.obtainable().stream().map(Rune::id).collect(Collectors.toSet()), seen);
        assertEquals(
                runes.obtainable().stream()
                        .flatMap(rune -> rune.job().stream())
                        .map(job -> job.id())
                        .collect(Collectors.toSet()),
                jobs);
        assertTrue(jobs.size() > 1, jobs.toString());
    }

    private Map<Rarity, Double> runeRarities(List<ItemStack> catches) {
        List<Rarity> rarities = catches.stream()
                .flatMap(stack -> runes.of(stack).stream())
                .map(Rune::rarity)
                .toList();
        Map<Rarity, Double> shares = new EnumMap<>(Rarity.class);
        rarities.forEach(rarity -> shares.merge(rarity, 100.0 / rarities.size(), Double::sum));
        return shares;
    }

    @Test
    void runeRaritiesAreHard() {
        Map<Rarity, Double> shares = runeRarities(catches(4 * ROLLS, 0));
        assertEquals(70, shares.get(Rarity.COMMON), 1.5);
        assertEquals(22, shares.get(Rarity.UNCOMMON), 1.5);
        assertEquals(6.5, shares.get(Rarity.RARE), 1);
        assertEquals(1.3, shares.get(Rarity.EPIC), 0.4);
        assertEquals(0.2, shares.getOrDefault(Rarity.LEGENDARY, 0.0), 0.15);
    }

    @Test
    void luckShiftsTheRarityOddsButNotTheKinds() {
        List<ItemStack> plain = catches(ROLLS, 0);
        List<ItemStack> lucky = catches(ROLLS, 0.5);
        Map<Rarity, Double> before = runeRarities(plain);
        Map<Rarity, Double> after = runeRarities(lucky);
        assertTrue(after.get(Rarity.COMMON) < before.get(Rarity.COMMON) - 8, after.toString());
        assertTrue(after.get(Rarity.RARE) > before.get(Rarity.RARE) + 3, after.toString());
        shares(plain).forEach((kind, share) -> assertEquals(share, shares(lucky).get(kind), 0.7, kind));
    }

    @Test
    void everyResultHasARarity() {
        Random random = new Random(7);
        for (int i = 0; i < 5_000; i++) {
            assertNotNull(loot.roll(UUID.randomUUID(), SpotFamily.OCEAN, 1, random).orElseThrow().rarity());
        }
    }

    @Test
    void aPlayerLuckIsTheSumOfTheBonuses() {
        assertEquals(0, loot.luck(player));
        loot.addLuckBonus(p -> 0.1);
        loot.addLuckBonus(p -> 0.2);
        assertEquals(0.3, loot.luck(player), 1e-9);
    }

    @Test
    void theVanillaCatchIsReplacedAndAnnounced() {
        List<FishingCatchEvent> caught = new ArrayList<>();
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void onCatch(FishingCatchEvent event) {
                                caught.add(event);
                            }
                        },
                        plugin);
        Location bobber = new Location(world, 0, 64, 0);
        // An enchanted book stands for the vanilla loot: it must not stay, and must not become a Cache.
        Item item = world.dropItem(bobber, new ItemStack(Material.ENCHANTED_BOOK));
        FishHookMock hook = new FishHookMock(server, UUID.randomUUID());
        hook.setLocation(bobber);

        server.getPluginManager()
                .callEvent(new PlayerFishEvent(player, item, hook, PlayerFishEvent.State.CAUGHT_FISH));

        assertEquals(1, caught.size());
        assertEquals(caught.getFirst().drop().icon(), item.getItemStack());
    }
}

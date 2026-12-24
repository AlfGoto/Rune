package com.alfgoto.rune.content.caches;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.StructureLootConfig;
import com.alfgoto.rune.gameplay.caches.Caches;
import com.alfgoto.rune.gameplay.structureloot.StructureLoot;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.WitherMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Where Cursed Caches are found (docs/cursed-runes/sources.md). */
class CursedSourcesTest {

    private static final Map<String, Double> CHESTS = Map.of(
            "minecraft:chests/ruined_portal", 0.10,
            "minecraft:chests/shipwreck_treasure", 0.10,
            "minecraft:chests/stronghold_corridor", 0.15,
            "minecraft:chests/stronghold_crossing", 0.15,
            "minecraft:chests/stronghold_library", 0.25,
            "minecraft:chests/igloo_chest", 0.25,
            "minecraft:chests/ancient_city", 0.10);

    /** A roll that always succeeds. */
    private static final Random LUCKY = new Random() {
        @Override
        public double nextDouble() {
            return 0;
        }
    };

    private ServerMock server;
    private RunePlugin plugin;
    private Caches caches;

    private final List<BlockPopulator> populators = new ArrayList<>();
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // As in CursedCacheTest: the player joins before the plugin loads, in a world that has populators, else
        // MockBukkit skips the test.
        server.addWorld(new WorldMock() {
            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        });
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        caches = plugin.context().get(Caches.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void eachChestTableHasItsChance() {
        Map<String, Double> shipped = plugin.context().config().structureLoot().entries().stream()
                .filter(e -> e.id().equals(Caches.itemId(Rarity.CURSED)))
                .collect(Collectors.toMap(StructureLootConfig.Entry::table, StructureLootConfig.Entry::chance));
        assertEquals(CHESTS, shipped);
    }

    @Test
    void noJobLevelNorEvenAPlayerIsNeeded() {
        StructureLoot loot = plugin.context().get(StructureLoot.class);
        for (String table : CHESTS.keySet()) {
            // A new player (Job Level 0 everywhere), then no player (a chest broken before it was opened).
            for (UUID opener : new UUID[] {player.getUniqueId(), null}) {
                List<ItemStack> found = loot.roll(opener, table, LUCKY).stream()
                        .map(StructureLoot.Result::stack)
                        .toList();
                assertEquals(1, cursed(found), table);
            }
        }
    }

    @Test
    void everyWitherDropsExactlyOne() {
        for (int i = 0; i < 5; i++) {
            assertEquals(1, cursed(dropsOfDeath(new WitherMock(server, UUID.randomUUID()))));
        }
    }

    @Test
    void otherMobsDropNone() {
        assertTrue(dropsOfDeath(new ZombieMock(server, UUID.randomUUID())).isEmpty());
    }

    private List<ItemStack> dropsOfDeath(LivingEntity mob) {
        List<ItemStack> drops = new ArrayList<>();
        DamageSource source = DamageSource.builder(DamageType.GENERIC).build();
        server.getPluginManager().callEvent(new EntityDeathEvent(mob, source, drops));
        return drops;
    }

    private long cursed(List<ItemStack> stacks) {
        return stacks.stream()
                .filter(stack -> caches.rarityOf(stack).orElse(null) == Rarity.CURSED)
                .mapToLong(ItemStack::getAmount)
                .sum();
    }
}

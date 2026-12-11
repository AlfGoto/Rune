package com.alfgoto.rune.visuals.relicparticles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RelicParticle;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class RelicParticlesTest {

    static final List<String> RELICS = List.of(
            "warden_pickaxe",
            "starbreaker",
            "harvest_moon",
            "worldheart",
            "sandworm",
            "timberfall",
            "evokers_hatchet",
            "creaking_axe",
            "motherroot",
            "worldfeller",
            "grovewarden",
            "tidecarver",
            "rift");

    private ServerMock server;
    private RunePlugin plugin;
    private ItemRegistry items;
    private PlayerMock player;
    private final List<RelicParticle> shown = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private RelicParticles task(double roll) {
        return new RelicParticles(plugin, items, (p, particle) -> shown.add(particle), () -> roll);
    }

    private ItemStack relic(String id) {
        return items.create(items.get(id), 1);
    }

    @Test
    void everyRelicHasParticles() {
        for (String id : RELICS) {
            assertFalse(items.get(id).toolSpec().orElseThrow().particles().isEmpty(), id);
        }
    }

    @Test
    void relicInMainHandShowsItsParticles() {
        player.getInventory().setItemInMainHand(relic("timberfall"));
        task(0).pulse(player);
        assertEquals(items.get("timberfall").toolSpec().orElseThrow().particles(), shown);
    }

    @Test
    void nothingInOffHandOrInventory() {
        player.getInventory().setItemInOffHand(relic("timberfall"));
        player.getInventory().setItem(5, relic("starbreaker"));
        task(0).pulse(player);
        assertTrue(shown.isEmpty());
    }

    @Test
    void plainItemsShowNothing() {
        player.getInventory().setItemInMainHand(new ItemStack(Material.DIAMOND_PICKAXE));
        task(0).pulse(player);
        assertTrue(shown.isEmpty());
        player.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
        task(0).pulse(player);
        assertTrue(shown.isEmpty());
    }

    @Test
    void rareParticleOnlyPopsOnALowRoll() {
        player.getInventory().setItemInMainHand(relic("warden_pickaxe"));
        task(0.99).pulse(player);
        assertTrue(shown.stream().noneMatch(p -> p.particle() == Particle.SCULK_CHARGE));
        shown.clear();
        task(0.01).pulse(player);
        assertTrue(shown.stream().anyMatch(p -> p.particle() == Particle.SCULK_CHARGE));
    }

    @Test
    void oneTaskCoversEveryPlayer() {
        PlayerMock other = server.addPlayer();
        player.getInventory().setItemInMainHand(relic("starbreaker"));
        other.getInventory().setItemInMainHand(relic("starbreaker"));
        task(0).run();
        assertEquals(2, shown.size());
    }
}

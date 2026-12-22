package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import com.destroystokyo.paper.event.player.PlayerJumpEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.attribute.AttributeInstanceMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Moon Jump (docs/jobs/agility.md): gravity per Rank, and when gravity is normal again. */
class MoonJumpTest {

    private static final double NORMAL = 0.08;

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit reports what it lacks by SKIPPING the test, so keep this setup: the player joins before the
        // plugin loads (no getVirtualHost for the pack join listener), in a world that has populators (Custom ores).
        WorldMock world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        };
        server.addWorld(world);
        player = new GravityPlayer(server);
        server.addPlayer(player);
        plugin = MockBukkit.load(RunePlugin.class);
        player.teleport(new Location(world, 0, 64, 0));
        player.setOnGround(true);
    }

    /** A mock player has no gravity attribute, and MockBukkit cannot register one: give it one. */
    private static final class GravityPlayer extends PlayerMock {

        private final AttributeInstanceMock gravity = new AttributeInstanceMock(Attribute.GRAVITY, NORMAL);

        GravityPlayer(ServerMock server) {
            super(server, "Jumper");
        }

        @Override
        public AttributeInstance getAttribute(Attribute attribute) {
            return attribute == Attribute.GRAVITY ? gravity : super.getAttribute(attribute);
        }
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune moonJump() {
        return plugin.context().get(RuneRegistry.class).get("moon_jump");
    }

    private void wearBoots(int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack boots = items.create(items.get("gale_rare_boots"), 1);
        assertEquals(
                ToolLoadout.Result.INSTALLED,
                plugin.context().get(ToolLoadout.class).install(boots, moonJump(), rank));
        player.getInventory().setBoots(boots);
        beat();
    }

    private void beat() {
        server.getScheduler().performTicks(4);
    }

    private double gravity() {
        return player.getAttribute(Attribute.GRAVITY).getValue();
    }

    @Test
    void itIsARareBootsRuneWithMaxRankNine() {
        assertEquals(Rarity.RARE, moonJump().rarity());
        assertEquals(Set.of(Fit.BOOTS), moonJump().fits());
        assertEquals(9, moonJump().maxRank().orElseThrow());
    }

    @Test
    void eachRankTakesTenPercentOfGravityAway() {
        for (int rank = 1; rank <= 9; rank++) {
            assertEquals(10.0 * rank, moonJump().effect().valueAt(rank), 1e-9);
        }
        wearBoots(5);
        assertEquals(NORMAL * 0.5, gravity(), 1e-9);
    }

    @Test
    void takingTheBootsOffGivesNormalGravityBack() {
        wearBoots(3);
        assertEquals(NORMAL * 0.7, gravity(), 1e-9);
        player.getInventory().setBoots(null);
        beat();
        assertEquals(NORMAL, gravity(), 1e-9);
    }

    @Test
    void sneakingInTheAirRemovesItAndLandingGivesItBack() {
        wearBoots(5);
        player.setOnGround(false);
        beat();
        assertEquals(NORMAL * 0.5, gravity(), 1e-9, "in the air without sneaking");
        player.setSneaking(true);
        beat();
        assertEquals(NORMAL, gravity(), 1e-9, "sneaking in the air");
        player.setOnGround(true);
        beat();
        assertEquals(NORMAL * 0.5, gravity(), 1e-9, "landed, still sneaking");
    }

    @Test
    void itIsOffWhileGliding() {
        wearBoots(5);
        player.setGliding(true);
        beat();
        assertEquals(NORMAL, gravity(), 1e-9);
        player.setGliding(false);
        beat();
        assertEquals(NORMAL * 0.5, gravity(), 1e-9);
    }

    @Test
    void aRiderGetsNormalGravity() {
        wearBoots(5);
        Entity horse = player.getWorld().spawnEntity(player.getLocation(), EntityType.HORSE);
        horse.addPassenger(player);
        beat();
        assertEquals(NORMAL, gravity(), 1e-9, "riding");
        horse.removePassenger(player);
        beat();
        assertEquals(NORMAL * 0.5, gravity(), 1e-9, "back on foot");
    }

    @Test
    void onlyALowGravityJumpFiresTheEffect() {
        List<String> fired = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void on(EffectUsedEvent event) {
                fired.add(event.effectId());
            }
        }, plugin);
        jump();
        assertEquals(List.of(), fired, "no Rune");
        wearBoots(1);
        jump();
        assertEquals(List.of("moon_jump"), fired);
        player.setSneaking(true);
        jump();
        assertEquals(List.of("moon_jump"), fired, "a sneak jump is a normal jump");
    }

    private void jump() {
        server.getPluginManager()
                .callEvent(new PlayerJumpEvent(player, player.getLocation(), player.getLocation().add(0, 0.4, 0)));
    }
}

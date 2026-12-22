package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.attributes.AttributeLayers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.PlayerLoadout;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.event.player.PlayerToggleSneakEvent;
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

/** The Ice Skater Rune: the slide while sprinting, the speed that grows, what clears it and what it stacks with. */
class IceSkaterTest {

    /** 3 s of sprint, plus the beat that starts the slide. */
    private static final int FULL = 62;

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private ItemRegistry items;
    private double baseSpeed;
    private double baseFriction;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads (no getVirtualHost for
        // the pack join listener), in a world that has populators (Custom ores).
        server.addWorld(new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }
        });
        player = new SkaterMock(server);
        server.addPlayer(player);
        plugin = MockBukkit.load(RunePlugin.class);
        items = plugin.context().get(ItemRegistry.class);
        baseSpeed = speed();
        baseFriction = friction();
    }

    /** MockBukkit players have no friction modifier (vanilla default 1). */
    private static final class SkaterMock extends PlayerMock {
        private final AttributeInstanceMock friction = new AttributeInstanceMock(Attribute.FRICTION_MODIFIER, 1);

        SkaterMock(ServerMock server) {
            super(server, "Skater");
        }

        @Override
        public AttributeInstance getAttribute(Attribute attribute) {
            return attribute == Attribute.FRICTION_MODIFIER ? friction : super.getAttribute(attribute);
        }

        /** Missing in MockBukkit, and Ground Slam asks on every sneak. */
        @Override
        public boolean isInLava() {
            return false;
        }
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune rune(String id) {
        return plugin.context().get(RuneRegistry.class).get(id);
    }

    private double speed() {
        return player.getAttribute(Attribute.MOVEMENT_SPEED).getValue();
    }

    private double friction() {
        return player.getAttribute(Attribute.FRICTION_MODIFIER).getValue();
    }

    private ItemStack item(String id) {
        return items.create(items.get(id), 1);
    }

    /** Gale boots with Ice Skater 3 (+45%), worn. */
    private void wearSkates() {
        ItemStack boots = item("gale_rare_boots");
        assertEquals(Result.INSTALLED, plugin.context().get(ToolLoadout.class).install(boots, rune("ice_skater"), 3));
        player.getInventory().setBoots(boots);
    }

    private void ticks(int ticks) {
        server.getScheduler().performTicks(ticks);
    }

    private void assertNormalGround() {
        assertEquals(baseSpeed, speed(), 1e-9);
        assertEquals(baseFriction, friction(), 1e-9);
    }

    @Test
    void anUncommonBootsRuneWithNoMaxRank() {
        assertEquals(Set.of(Fit.BOOTS), rune("ice_skater").fits());
        assertEquals(Rarity.UNCOMMON, rune("ice_skater").rarity());
        assertTrue(rune("ice_skater").maxRank().isEmpty());
        assertEquals(15, rune("ice_skater").effect().valueAt(1));
        assertEquals(75, rune("ice_skater").effect().valueAt(5));
    }

    @Test
    void theGroundIsSlipperyAndTheSpeedGrowsOverThreeSeconds() {
        wearSkates();
        player.setSprinting(true);

        ticks(2);
        assertEquals(baseSpeed, speed(), 1e-9);
        assertEquals(baseFriction * 0.035, friction(), 1e-9);
        ticks(30); // half of the 3 s
        assertEquals(baseSpeed * 1.225, speed(), 1e-9);
        ticks(30);
        assertEquals(baseSpeed * 1.45, speed(), 1e-9);
        ticks(100); // never above the Rank value
        assertEquals(baseSpeed * 1.45, speed(), 1e-9);
    }

    @Test
    void nothingWhileWalking() {
        wearSkates();
        ticks(FULL);
        assertNormalGround();
    }

    @Test
    void sneakingClearsItAtOnce() {
        wearSkates();
        player.setSprinting(true);
        ticks(FULL);

        server.getPluginManager().callEvent(new PlayerToggleSneakEvent(player, true));

        assertNormalGround(); // no beat in between
    }

    @Test
    void stoppingTheSprintClearsItAndTheSpeedStartsAgain() {
        wearSkates();
        player.setSprinting(true);
        ticks(FULL);

        player.setSprinting(false);
        ticks(2);
        assertNormalGround();

        player.setSprinting(true);
        ticks(2);
        assertEquals(baseSpeed, speed(), 1e-9);
    }

    @Test
    void swimmingGlidingAndFlyingClearIt() {
        wearSkates();
        player.setSprinting(true);

        ticks(FULL);
        player.setSwimming(true);
        ticks(2);
        assertNormalGround();
        player.setSwimming(false);

        ticks(FULL);
        player.setGliding(true);
        ticks(2);
        assertNormalGround();
        player.setGliding(false);

        ticks(FULL);
        player.setAllowFlight(true);
        player.setFlying(true);
        ticks(2);
        assertNormalGround();
    }

    @Test
    void takingTheBootsOffClearsIt() {
        wearSkates();
        player.setSprinting(true);
        ticks(FULL);

        player.getInventory().setBoots(null);
        ticks(2);

        assertNormalGround();
    }

    @Test
    void itStacksWithSwiftnessAndTheGalePieces() {
        // Enough Account Level for the Player Rune Capacity.
        plugin.context()
                .get(PlayerStorage.class)
                .set(player.getUniqueId(), "account/xp", Double.toString(new LevelCurve(200, 1.3).totalXpForLevel(100)));
        plugin.context().get(PlayerLoadout.class).install(player.getUniqueId(), rune("swiftness"), 2); // +10%
        player.getInventory().setHelmet(item("gale_rare_helmet"));
        player.getInventory().setLeggings(item("gale_rare_leggings"));
        wearSkates();
        ticks(10);
        double without = speed();
        assertTrue(without > baseSpeed * 1.1, "Swiftness and the Gale pieces make the player faster");

        player.setSprinting(true);
        ticks(FULL);

        assertEquals(without * 1.45, speed(), 1e-9);
        player.setSprinting(false);
        ticks(2);
        assertEquals(without, speed(), 1e-9);
    }

    @Test
    void theSlideDoesNotTouchOtherLayers() {
        AttributeLayers layers = new AttributeLayers(plugin);
        layers.set(player, Attribute.FRICTION_MODIFIER, "other_effect", 1.0, Operation.MULTIPLY_SCALAR_1);
        wearSkates();
        player.setSprinting(true);
        ticks(2);
        assertEquals(baseFriction * 2 * 0.035, friction(), 1e-9);

        player.setSprinting(false);
        ticks(2);

        assertEquals(baseFriction * 2, friction(), 1e-9);
    }
}

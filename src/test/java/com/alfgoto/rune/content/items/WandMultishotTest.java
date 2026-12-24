package com.alfgoto.rune.content.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.CooldownService;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.LargeFireball;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Multishot on wands (docs/jobs/combat-archery/wand-multishot.md). */
class WandMultishotTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;
    private WorldMock world;
    /** One entry per beam drawn. */
    private final List<EffectUsedEvent> beams = new ArrayList<>();
    private int fireballs;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads, in a world that has
        // populators (Custom ores) and a block ray trace (the laser).
        world = new WorldMock() {
            private final List<BlockPopulator> populators = new ArrayList<>();

            @Override
            public List<BlockPopulator> getPopulators() {
                return populators;
            }

            @Override
            public RayTraceResult rayTraceBlocks(
                    Location start, Vector direction, double range, FluidCollisionMode fluids, boolean passable) {
                return null;
            }
        };
        server.addWorld(world);
        player = new PlayerMock(server, "Caster") {
            @Override
            public <T extends Projectile> T launchProjectile(Class<? extends T> type, Vector velocity) {
                if (type == LargeFireball.class) {
                    fireballs++;
                }
                return super.launchProjectile(type, velocity);
            }
        };
        server.addPlayer(player);
        plugin = MockBukkit.load(RunePlugin.class);
        player.teleport(new Location(world, 0, 64, 0));
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onEffect(EffectUsedEvent event) {
                // The wands' looks, and the Laser Rune's.
                if (event.effectId().startsWith("wand_laser_") || event.effectId().equals("laser")) {
                    beams.add(event);
                }
            }
        }, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    /** Puts the wand in the hand, with each rune at its rank. */
    private void hold(String wand, Object... runesAndRanks) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ToolLoadout loadout = plugin.context().get(ToolLoadout.class);
        ItemStack stack = items.create(items.get(wand), 1);
        for (int i = 0; i < runesAndRanks.length; i += 2) {
            var rune = plugin.context().get(RuneRegistry.class).get((String) runesAndRanks[i]);
            assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(stack, rune, (int) runesAndRanks[i + 1]));
        }
        player.getInventory().setItemInMainHand(stack);
        plugin.context().get(ActiveEffects.class).refresh(player);
    }

    private void click() {
        server.getPluginManager().callEvent(new PlayerInteractEvent(
                player,
                Action.RIGHT_CLICK_AIR,
                player.getInventory().getItemInMainHand(),
                null,
                BlockFace.SELF,
                EquipmentSlot.HAND));
    }

    /** Ends the player's cooldowns (they run on the real clock). */
    private void recharge() {
        plugin.context()
                .get(CooldownService.class)
                .onQuit(new PlayerQuitEvent(player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));
    }

    /** MockBukkit has no damage(amount, source): this zombie only records its hits. */
    private final class Target extends ZombieMock {
        private final List<Double> hits = new ArrayList<>();

        private Target() {
            super(WandMultishotTest.this.server, UUID.randomUUID());
        }

        @Override
        public void damage(double amount, DamageSource source) {
            hits.add(amount);
        }
    }

    private Target zombie(double x, double z) {
        Target zombie = new Target();
        zombie.setLocation(new Location(world, x, 64.5, z));
        server.registerEntity(zombie);
        return zombie;
    }

    @Test
    void rankNAddsNBeamsAndEachDoesFullDamage() {
        hold("starfall_wand", "multishot", 3);
        Target mob = zombie(0, 4);

        click();

        assertEquals(4, beams.size());
        assertEquals(List.of(8.0, 8.0, 8.0, 8.0), mob.hits);
    }

    @Test
    void withoutMultishotThereIsOneBeam() {
        hold("starfall_wand");
        Target mob = zombie(0, 4);

        click();

        assertEquals(1, beams.size());
        assertEquals(List.of(8.0), mob.hits);
    }

    @Test
    void theLaserRunesBeamsUseTheSameConeVeryNarrow() {
        hold("test_bow", "laser", 2, "multishot", 2);

        click();

        List<Double> off = beams.stream()
                .map(beam -> beam.center().toVector().subtract(player.getEyeLocation().toVector()))
                .map(beam -> Math.toDegrees((double) beam.angle(player.getEyeLocation().getDirection())))
                .toList();
        assertEquals(3, off.size());
        assertEquals(0, off.get(0), 1e-2, "the base beam goes where one looks");
        assertEquals(0.8 * Math.sqrt(0.5), off.get(1), 1e-2);
        assertEquals(0.8, off.get(2), 1e-2);
    }

    @Test
    void theExtraBeamsMakeARoundConeAroundTheAim() {
        hold("starfall_wand", "multishot", 4);

        click();

        Location aim = beams.getFirst().center();
        Vector look = aim.toVector().subtract(player.getEyeLocation().toVector());
        assertTrue(look.angle(player.getEyeLocation().getDirection()) < 1e-3, "the first beam goes where one looks");
        List<Vector> turns = beams.stream()
                .skip(1)
                .map(beam -> beam.center().toVector().subtract(aim.toVector()))
                .toList();
        List<Double> off = beams.stream()
                .skip(1)
                .map(beam -> beam.center().toVector().subtract(player.getEyeLocation().toVector()))
                .map(beam -> Math.toDegrees((double) beam.angle(player.getEyeLocation().getDirection())))
                .toList();
        // 4 extra beams: a spiral that ends 1 degree from the aim.
        for (int i = 0; i < 4; i++) {
            assertEquals(Math.sqrt((i + 1) / 4.0), off.get(i), 1e-2, off.toString());
        }
        assertTrue(turns.stream().anyMatch(turn -> Math.abs(turn.getY()) > 0.1), "height: " + turns);
    }

    @Test
    void theWholeShotHasOneCooldown() {
        hold("adept_wand", "multishot", 2);

        click();
        click();

        assertEquals(3, beams.size(), "the second click is still on cooldown");
        double left = plugin.context().get(CooldownService.class).remaining(player.getUniqueId(), "wand_laser");
        assertTrue(left > 0 && left <= 1 / 1.25, "one shot's cooldown: " + left);
    }

    @Test
    void homingAloneBendsTheOneBeamAndAddsNone() {
        hold("starfall_wand", "homing", 1);
        Target left = zombie(2, 10);
        Target right = zombie(-2, 10);

        click();

        assertEquals(1, beams.size());
        assertEquals(1, left.hits.size() + right.hits.size(), "the one beam bends to one of them");
    }

    @Test
    void withHomingEachBeamPicksItsOwnMob() {
        hold("starfall_wand", "multishot", 1, "homing", 1);
        Target left = zombie(2, 10);
        Target right = zombie(-2, 10);

        click();

        assertEquals(1, left.hits.size());
        assertEquals(1, right.hits.size());
    }

    @Test
    void aFireballShotStaysOneFireball() {
        hold("ghast_wand", "multishot", 3);

        for (int shot = 1; shot <= 3; shot++) {
            click();
            recharge();
            assertEquals(shot < 3 ? 0 : 1, fireballs, "shot " + shot);
        }
        assertEquals(12, beams.size());
    }

    @Test
    void sunfireBeamsThatLandTogetherBurstOnce() {
        Location at = new Location(world, 0, 64, 10);
        Location close = new Location(world, 0.5, 64, 10);
        Location apart = new Location(world, 4, 64, 10);

        assertEquals(List.of(at, apart), PhoenixBurstListener.spots(List.of(at, close, apart)));
    }

    @Test
    void aSunfireShotOnOneMobBurstsOnce() {
        List<EffectUsedEvent> bursts = new ArrayList<>();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            public void onEffect(EffectUsedEvent event) {
                if (event.effectId().equals(PhoenixBurstListener.EFFECT_ID)) {
                    bursts.add(event);
                }
            }
        }, plugin);
        hold("sunfire", "multishot", 2);
        zombie(0, 4);

        click();

        assertEquals(1, bursts.size());
    }
}

package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.triggers.ClickType;
import com.alfgoto.rune.foundations.triggers.RuneClickEvent;
import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import com.alfgoto.rune.gameplay.effects.RankValues;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.weapons.HomingListener;
import com.alfgoto.rune.gameplay.weapons.LaserShot;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.gameplay.weapons.ShotWeapon;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponCopy;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.CowMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Arrow Rain: the Rune numbers, one volley (count and radius), and no cooldown when nothing is aimed. */
class ArrowRainTest {

    private ServerMock server;
    private RunePlugin plugin;
    private World world;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        // MockBukkit SKIPS a test on what it lacks: it has no getVirtualHost for the pack join listener.
        PlayerJoinEvent.getHandlerList().unregister(plugin);
        world = openWorld();
    }

    /** MockBukkit has no block ray trace: here nothing stops a beam. */
    private World openWorld() {
        WorldMock mock = new WorldMock() {
            @Override
            public RayTraceResult rayTraceBlocks(
                    Location start, Vector direction, double range, FluidCollisionMode fluids, boolean passable) {
                return null;
            }
        };
        mock.setName("rain");
        server.addWorld(mock);
        return mock;
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private ArrowRain rain() {
        return new ArrowRain(
                new ArrowRain.Settings(4, 14, 1.5),
                plugin.context().get(WeaponCopies.class),
                new ShotWeapon(plugin),
                plugin.context().get(LaserShot.class),
                null,
                plugin.context().get(HomingListener.class));
    }

    private static WeaponCopy bow(int multishot) {
        List<Stacking.Source> sources = multishot == 0
                ? List.of()
                : List.of(new Stacking.Source(Multishot.EFFECT, multishot));
        return new WeaponCopy(new ItemStack(Material.BOW), false, 6, 1, sources);
    }

    @Test
    void isAnEpicActiveBowRuneWithRadius3To9AndCooldown5() {
        var rune = plugin.context().get(RuneRegistry.class).get("arrow_rain");
        assertEquals(Rarity.EPIC, rune.rarity());
        assertEquals(Set.of(Fit.BOW_LIKE), rune.fits());
        assertTrue(rune.isActive());
        assertEquals(4, rune.maxRank().getAsInt());
        for (int rank = 1; rank <= 4; rank++) {
            assertEquals(2 * rank + 1, rune.effect().valueAt(rank));
            assertEquals(5, rune.cooldownSeconds(rank));
        }
    }

    @Test
    void theArrowsAreRadiusTimesFourPlusMultishot() {
        assertEquals(12, ArrowRain.arrows(3, 4, 0));
        assertEquals(20, ArrowRain.arrows(5, 4, 0));
        assertEquals(28, ArrowRain.arrows(7, 4, 0));
        assertEquals(36, ArrowRain.arrows(9, 4, 0));
        assertEquals(23, ArrowRain.arrows(5, 4, 3));
    }

    @Test
    void oneVolleyShootsAllItsArrowsInsideTheRadiusFromAbove() {
        Location center = new Location(world, 10.5, 70, -3.5);
        Player player = server.addPlayer();
        for (int radius : new int[] {3, 5, 7, 9}) {
            List<AbstractArrow> arrows = rain().volley(player, bow(2), center, radius);
            assertEquals(radius * 4 + 2, arrows.size());
            for (AbstractArrow arrow : arrows) {
                Location at = arrow.getLocation();
                assertTrue(Math.hypot(at.getX() - center.getX(), at.getZ() - center.getZ()) <= radius + 1e-6);
                assertTrue(at.getY() > center.getY() + 10);
                assertTrue(arrow.getVelocity().getY() < 0);
                assertEquals(player, arrow.getShooter());
            }
        }
    }

    @Test
    void moreArrowsThanBlocksStillShootsThemAll() {
        Location center = new Location(world, 0, 70, 0);
        assertEquals(80, ArrowRain.dropPoints(center, 3, 80, 14, new Random(1)).size());
    }

    @Test
    void arrowsStartUnderACeilingAndOutOfASlope() {
        // open sky: 14 above
        assertEquals(84, ArrowRain.freeY(y -> y < 70, 70, 14).getAsInt());
        // a ceiling at 75
        assertEquals(74, ArrowRain.freeY(y -> y < 70 || y >= 75, 70, 14).getAsInt());
        // the ground of this column is higher than the centre
        assertEquals(84, ArrowRain.freeY(y -> y < 73, 70, 14).getAsInt());
        // all solid
        assertTrue(ArrowRain.freeY(y -> true, 70, 14).isEmpty());
    }

    @Test
    void aBowShootsArrowsAndAWandRainsBeams() {
        assertFalse(ArrowRain.beams(bow(0)));
        assertTrue(ArrowRain.beams(new WeaponCopy(new ItemStack(Material.BLAZE_ROD), false, 4, 1, List.of())));
        assertTrue(ArrowRain.beams(new WeaponCopy(
                new ItemStack(Material.BOW), false, 6, 1, List.of(new Stacking.Source("laser", 1)))));
    }

    @Test
    void rainArrowsHurtEveryMobButNeverPlayersAllaysOrIgnoredMobs() {
        Player player = server.addPlayer();
        Location center = new Location(world, 0, 70, 0);
        AbstractArrow arrow = rain().volley(player, bow(0), center, 3).get(0);
        LivingEntity ignored = (LivingEntity) world.spawnEntity(center, EntityType.ZOMBIE);
        IgnoredMobs.mark(ignored);

        assertFalse(hitIsCancelled(arrow, (LivingEntity) world.spawnEntity(center, EntityType.COW)));
        assertFalse(hitIsCancelled(arrow, (LivingEntity) world.spawnEntity(center, EntityType.ZOMBIE)));
        assertTrue(hitIsCancelled(arrow, server.addPlayer()));
        assertTrue(hitIsCancelled(arrow, (LivingEntity) world.spawnEntity(center, EntityType.ALLAY)));
        assertTrue(hitIsCancelled(arrow, ignored));
    }

    @Test
    void aRainBeamHurtsACowButAnotherCopyBeamDoesNot() {
        Player player = server.addPlayer();
        Location center = new Location(world, 0.5, 70, 0.5);
        // MockBukkit cannot damage with a DamageSource: this cow just loses the health
        CowMock cow = new CowMock(server, UUID.randomUUID()) {
            @Override
            public void damage(double amount, DamageSource source) {
                setHealth(Math.max(0, getHealth() - amount));
            }
        };
        cow.setLocation(center);
        server.registerEntity(cow);
        double full = cow.getHealth();
        // Multishot 60: enough beams to use every block of the circle, the centre one too
        WeaponCopy laserBow = new WeaponCopy(
                new ItemStack(Material.BOW),
                false,
                6,
                1,
                List.of(new Stacking.Source("laser", 1), new Stacking.Source(Multishot.EFFECT, 60)));

        // The beam of the Allay Marksman: hostile mobs only
        Location above = center.clone().add(0, 10, 0).setDirection(new Vector(0, -1, 0));
        plugin.context().get(WeaponCopies.class)
                .beam(laserBow, player, above, plugin.context().get(LaserShot.class), "laser", 28, 0);
        assertEquals(full, cow.getHealth());

        rain().volley(player, laserBow, center, 3);
        assertTrue(cow.getHealth() < full);
    }

    @Test
    void turretArrowsStillOnlyHurtHostileMobs() {
        WeaponCopies copies = plugin.context().get(WeaponCopies.class);
        Player player = server.addPlayer();
        Location at = new Location(world, 0, 90, 0);
        var arrow = copies.shoot(bow(0), player, at, new Vector(0, -1, 0), new ShotWeapon(plugin), 1.5);

        assertTrue(hitIsCancelled(arrow, (LivingEntity) world.spawnEntity(at, EntityType.COW)));
        assertFalse(hitIsCancelled(arrow, (LivingEntity) world.spawnEntity(at, EntityType.ZOMBIE)));
    }

    @SuppressWarnings("removal")
    private boolean hitIsCancelled(AbstractArrow arrow, LivingEntity target) {
        var event = new EntityDamageByEntityEvent(arrow, target, EntityDamageEvent.DamageCause.PROJECTILE, 5);
        server.getPluginManager().callEvent(event);
        return event.isCancelled();
    }

    @Test
    void nothingAimedRunsNothingSoNoCooldownStarts() {
        Player player = server.addPlayer();
        List<Integer> casts = new ArrayList<>();
        Location[] aimed = {null};
        var binding = ArrowRainModule.effect(
                        who -> aimed[0],
                        (who, tool) -> Optional.of(bow(0)),
                        (who, copy, center, radius) -> casts.add(radius))
                .with(RankValues.of(3, 2, 4));
        var click = new RuneClickEvent(player, ClickType.RIGHT, new ItemStack(Material.BOW));

        // ActiveRunes only starts the cooldown when run() returns true
        assertFalse(binding.run(click, 2));
        assertTrue(casts.isEmpty());

        aimed[0] = new Location(world, 5, 70, 5);
        assertTrue(binding.run(click, 2));
        assertEquals(List.of(5), casts);
    }
}

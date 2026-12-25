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
            List<AbstractArrow> arrows = rain().volley(player, bow(2), center, radius).arrows();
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
        assertEquals(80, ArrowRain.dropPoints(center, 3, 80, 14, List.of(), new Random(1)).size());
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
        AbstractArrow arrow = rain().volley(player, bow(0), center, 3).arrows().get(0);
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
        CowMock cow = cow(center);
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
                .beam(laserBow, player, above, plugin.context().get(LaserShot.class), "laser", 28, false);
        assertEquals(full, cow.getHealth());

        rain().volley(player, laserBow, center, 3);
        assertTrue(cow.getHealth() < full);
    }

    @Test
    void moreMobsThanArrowsAndEveryMobIsStillHurt() {
        Player player = server.addPlayer();
        Location center = new Location(world, 0.5, 70, 0.5);
        List<CowMock> cows = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            cows.add(cow(center.clone().add((i % 5) * 0.4, 0, (i / 5) * 0.3)));
        }
        ArrowRain rain = rain();

        var volley = rain.volley(player, bow(0), center, 3);
        assertEquals(12, volley.arrows().size());
        rain.land(volley);

        cows.forEach(cow -> assertEquals(cow.getMaxHealth() - 6, cow.getHealth()));
    }

    @Test
    void theEdgeOfTheCircleIsHurtButNotOutsideOrAboveACeiling() {
        Player player = server.addPlayer();
        Location center = new Location(world, 0.5, 70, 0.5);
        CowMock edge = cow(center.clone().add(3, 0, 0));
        CowMock outside = cow(center.clone().add(3.2, 0, 0));
        world.getBlockAt(-2, 73, 0).setType(Material.STONE);
        CowMock upstairs = cow(center.clone().add(-2, 4, 0));
        ArrowRain rain = rain();

        rain.land(rain.volley(player, bow(0), center, 3));

        assertTrue(edge.getHealth() < edge.getMaxHealth());
        assertEquals(outside.getMaxHealth(), outside.getHealth());
        assertEquals(upstairs.getMaxHealth(), upstairs.getHealth());
    }

    @Test
    void aMobThatWalksInBeforeTheVolleyLandsIsHurt() {
        Player player = server.addPlayer();
        Location center = new Location(world, 0.5, 70, 0.5);
        CowMock cow = cow(center.clone().add(20, 0, 0));
        ArrowRain rain = rain();
        var volley = rain.volley(player, bow(0), center, 3);

        cow.setLocation(center);
        rain.land(volley);

        assertTrue(cow.getHealth() < cow.getMaxHealth());
    }

    @Test
    void aMobAnArrowHitTakesNoExtraHit() {
        Player player = server.addPlayer();
        Location center = new Location(world, 0.5, 70, 0.5);
        CowMock cow = cow(center);
        ArrowRain rain = rain();
        server.getPluginManager().registerEvents(rain, plugin);
        var volley = rain.volley(player, bow(0), center, 3);

        assertFalse(hitIsCancelled(volley.arrows().get(0), cow));
        rain.land(volley);

        assertEquals(cow.getMaxHealth(), cow.getHealth()); // only the event above: no extra hit
    }

    @Test
    void theArrowsAreAimedAtTheMobsFirst() {
        Location center = new Location(world, 0.5, 70, 0.5);
        List<Location> mobs = List.of(center.clone().add(2.7, 0, 0), center.clone().add(-1.3, 0, 1.9));

        List<Location> points = ArrowRain.dropPoints(center, 3, 12, 14, mobs, new Random(1));

        assertEquals(12, points.size());
        for (Location mob : mobs) {
            assertTrue(points.stream().anyMatch(at -> at.getX() == mob.getX() && at.getZ() == mob.getZ()));
        }
    }

    @Test
    void theRainReachesOnlyWhereItsArrowsCanFall() {
        // open ground, a slab under the feet, a slope above the centre, a floor under a roof
        assertTrue(ArrowRain.reaches(y -> y < 70, 70, 70, 14));
        assertTrue(ArrowRain.reaches(y -> y <= 70, 70, 70, 14));
        assertTrue(ArrowRain.reaches(y -> y < 73, 73, 70, 14));
        assertTrue(ArrowRain.reaches(y -> y < 70 || y == 73, 70, 70, 14));
        // on top of that ceiling, in a cave below the ground
        assertFalse(ArrowRain.reaches(y -> y < 70 || y == 73, 74, 70, 14));
        assertFalse(ArrowRain.reaches(y -> y < 70 && y != 60, 60, 70, 14));
    }

    /** A cow that loses health (MockBukkit cannot damage with a DamageSource). */
    private CowMock cow(Location at) {
        CowMock cow = new CowMock(server, UUID.randomUUID()) {
            @Override
            public void damage(double amount, DamageSource source) {
                setHealth(Math.max(0, getHealth() - amount));
            }
        };
        cow.setLocation(at);
        server.registerEntity(cow);
        return cow;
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

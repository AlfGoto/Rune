package com.alfgoto.rune.gameplay.quicksand;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.gameplay.combat.IgnoredMobs;
import java.util.List;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Cow;
import org.bukkit.entity.ElderGuardian;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Ghast;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Vex;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.entity.Wolf;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ExplosionPrimeEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.entity.ZombieMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class SwallowsTest {

    /** A zombie whose ground and water state the test sets. */
    private static final class Standing extends ZombieMock {
        boolean onGround = true;
        boolean inWater;
        private boolean despawns = true;
        boolean shown = true;

        Standing(ServerMock server) {
            super(server, UUID.randomUUID());
        }

        @Override
        public boolean isOnGround() {
            return onGround;
        }

        @Override
        public boolean isInWater() {
            return inWater;
        }

        @Override
        public boolean isInLava() {
            return false;
        }

        @Override
        public boolean getRemoveWhenFarAway() {
            return despawns;
        }

        @Override
        public void setRemoveWhenFarAway(boolean remove) {
            despawns = remove;
        }

        @Override
        public void setVisibleByDefault(boolean visible) {
            shown = visible;
        }

        @Override
        public boolean isLeashed() {
            return false;
        }
    }

    private static final Swallows.SandShow NO_SAND = (center, radius) -> new Swallows.SandShow.Shown() {
        @Override
        public void turn(int age) {}

        @Override
        public void remove() {}
    };

    /** 4 s under the ground. */
    private static final int UNDER = 80;

    private static final int WHOLE = Swallows.SINK_TICKS + UNDER + Swallows.CLIMB_TICKS;

    private ServerMock server;
    private WorldMock world;
    private Swallows swallows;
    private PlayerMock player;
    private Location ground;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        swallows = new Swallows(NO_SAND);
        server.getPluginManager().registerEvents(new SwallowListener(swallows), MockBukkit.createMockPlugin());
        player = server.addPlayer();
        ground = new Location(world, 0.5, 5, 0.5);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Standing zombie() {
        Standing zombie = new Standing(server);
        server.registerEntity(zombie);
        zombie.teleport(ground.clone().add(1, 0, 0));
        return zombie;
    }

    private void open() {
        swallows.open(player, ground, 3, UNDER);
    }

    private void ticks(int count) {
        for (int i = 0; i < count; i++) {
            swallows.tick();
        }
    }

    private void assertNormal(Standing zombie) {
        assertFalse(Swallows.isSwallowed(zombie));
        assertFalse(IgnoredMobs.isIgnored(zombie));
        assertTrue(zombie.hasAI());
        assertFalse(zombie.isSilent());
        assertTrue(zombie.getRemoveWhenFarAway());
        assertTrue(zombie.shown);
        assertEquals(5, zombie.getLocation().getY(), 1e-9);
    }

    @Test
    void sinksStaysThenComesBackWithTheSameHealth() {
        Standing zombie = zombie();
        zombie.setHealth(7);

        open();
        ticks(Swallows.SINK_TICKS);
        assertTrue(Swallows.isSwallowed(zombie));
        assertTrue(zombie.getLocation().getY() < 5 - zombie.getHeight());

        ticks(UNDER - 1);
        assertTrue(zombie.getLocation().getY() < 5 - zombie.getHeight(), "still under after the 4 s");

        ticks(Swallows.CLIMB_TICKS + 1);
        assertNormal(zombie);
        assertEquals(7, zombie.getHealth(), 1e-9);
    }

    @Test
    void aMobWalkingInDuringTheFirstSecondSinksToo() {
        open();
        ticks(5);
        Standing late = zombie();
        ticks(2);
        assertTrue(Swallows.isSwallowed(late));
        ticks(WHOLE);
        assertNormal(late);
    }

    @Test
    void aMobWalkingInLaterIsSafe() {
        open();
        ticks(Swallows.SINK_TICKS + 1);
        Standing late = zombie();
        ticks(Swallows.CIRCLE_TICKS);
        assertFalse(Swallows.isSwallowed(late));
    }

    @Test
    void flyingSwimmingAndFarMobsAreSafe() {
        Standing jumping = zombie();
        jumping.onGround = false;
        Standing swimming = zombie();
        swimming.inWater = true;
        Standing far = zombie();
        far.teleport(ground.clone().add(6, 0, 0));
        Standing prop = zombie();
        IgnoredMobs.mark(prop);

        open();

        for (Standing safe : List.of(jumping, swimming, far, prop)) {
            assertFalse(Swallows.isSwallowed(safe));
        }
        assertTrue(IgnoredMobs.isIgnored(prop), "a prop keeps its tag");
    }

    @Test
    void bossesPlayersPetsAnimalsAndFlyersAreNeverSwallowed() {
        for (Class<? extends Entity> type : List.of(EnderDragon.class, Wither.class, Warden.class,
                ElderGuardian.class, Ghast.class, Phantom.class, Vex.class, Cow.class, Wolf.class)) {
            assertFalse(Swallows.canSwallow(world.spawn(ground, type)), type.getSimpleName());
        }
        assertFalse(Swallows.canSwallow(player));
        assertTrue(Swallows.canSwallow(zombie()));
    }

    @Test
    void underTheGroundNoDamageInOrOut() {
        Standing zombie = zombie();
        open();
        ticks(Swallows.SINK_TICKS + 1);

        assertTrue(damage(zombie, EntityDamageEvent.DamageCause.SUFFOCATION).isCancelled());
        assertFalse(damage(zombie, EntityDamageEvent.DamageCause.KILL).isCancelled(), "/kill works");
        var hit = new EntityDamageByEntityEvent(
                player, zombie, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 4);
        server.getPluginManager().callEvent(hit);
        assertTrue(hit.isCancelled());
        var back = new EntityDamageByEntityEvent(
                zombie, player, EntityDamageEvent.DamageCause.ENTITY_ATTACK, 4);
        server.getPluginManager().callEvent(back);
        assertTrue(back.isCancelled());
        var boom = new ExplosionPrimeEvent(zombie, 3, false);
        server.getPluginManager().callEvent(boom);
        assertTrue(boom.isCancelled());
        assertTrue(IgnoredMobs.isIgnored(zombie), "no Rune targets it");
    }

    private EntityDamageEvent damage(Entity entity, EntityDamageEvent.DamageCause cause) {
        var event = new EntityDamageEvent(entity, cause, 4);
        server.getPluginManager().callEvent(event);
        return event;
    }

    @Test
    void theStopGivesEveryMobBack() {
        Standing zombie = zombie();
        open();
        ticks(30);
        swallows.releaseAll();
        assertNormal(zombie);
    }

    @Test
    void aChunkUnloadGivesTheMobBack() {
        Standing zombie = zombie();
        open();
        ticks(30);
        server.getPluginManager()
                .callEvent(new EntitiesUnloadEvent(zombie.getChunk(), List.of(zombie)));
        assertNormal(zombie);
    }

    @Test
    void aMobSavedUnderTheGroundIsGivenBackOnLoadAfterACrash() {
        Standing zombie = zombie();
        zombie.setHealth(9);
        open();
        ticks(30);
        // A new server: nothing in memory, only what is saved on the mob.
        Swallows afterCrash = new Swallows(NO_SAND);
        new SwallowListener(afterCrash).onLoad(new EntitiesLoadEvent(zombie.getChunk(), List.of(zombie)));
        assertNormal(zombie);
        assertEquals(9, zombie.getHealth(), 1e-9);
    }

    @Test
    void aBlockPlacedOnTopMakesItClimbAboveIt() {
        Standing zombie = zombie();
        open();
        ticks(30);
        world.getBlockAt(1, 5, 0).setType(Material.STONE);
        swallows.releaseAll();
        assertEquals(6, zombie.getLocation().getY(), 1e-9);
    }

    @Test
    void noBlockChanges() {
        zombie();
        List<Material> before = column();
        open();
        ticks(WHOLE + 1);
        assertEquals(before, column());
    }

    private List<Material> column() {
        return java.util.stream.IntStream.rangeClosed(0, 8)
                .mapToObj(y -> world.getBlockAt(1, y, 0).getType())
                .toList();
    }
}

package com.alfgoto.rune.gameplay.weapons;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.text.Rarity;
import java.util.List;
import java.util.Set;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The laser shot and the Laser Rune (docs/jobs/combat-archery.md, Q13 / Q14). */
class LaserShotTest {

    private RunePlugin plugin;

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static BoundingBox boxAt(double x) {
        return new BoundingBox(x - 0.3, -0.5, -0.3, x + 0.3, 1.5, 0.3);
    }

    @Test
    void theBeamHitsEveryMobOnTheLineUpToTheRange() {
        List<BoundingBox> boxes = List.of(boxAt(5), boxAt(10), boxAt(14), boxAt(20));
        List<Integer> hit = LaserShot.hitIndexes(new Vector(0, 0.5, 0), new Vector(1, 0, 0), 15, boxes);
        assertEquals(List.of(0, 1, 2), hit);
    }

    @Test
    void aMobOffTheLineIsMissed() {
        BoundingBox beside = new BoundingBox(4.7, -0.5, 2, 5.3, 1.5, 2.6);
        List<Integer> hit =
                LaserShot.hitIndexes(new Vector(0, 0.5, 0), new Vector(1, 0, 0), 15, List.of(beside, boxAt(8)));
        assertEquals(List.of(1), hit);
    }

    @Test
    void aMobBehindThePlayerIsMissed() {
        List<Integer> hit = LaserShot.hitIndexes(new Vector(0, 0.5, 0), new Vector(1, 0, 0), 15, List.of(boxAt(-5)));
        assertTrue(hit.isEmpty());
    }

    @Test
    void theCooldownIsOneSecondShortenedByAttackSpeed() {
        assertEquals(1.0, LaserShot.cooldownSeconds(1, 0), 1e-9);
        assertEquals(0.5, LaserShot.cooldownSeconds(1, 100), 1e-9);
        assertEquals(1 / 1.4, LaserShot.cooldownSeconds(1, 40), 1e-9);
    }

    @Test
    void multishotBeamsStayNearlyParallel() {
        double step = plugin.context().config().runeNumber("laser", "multishot-spread-degrees").getAsDouble();
        for (int rank = 1; rank <= 4; rank++) {
            double widest = Multishot.coneDegrees(rank, step, 2);
            assertTrue(15 * Math.tan(Math.toRadians(widest)) < 1.5);
        }
    }

    @Test
    void theRuneIsEpicBowLikeWithMaxRankFourAndRangeByRank() {
        Rune rune = plugin.context().get(RuneRegistry.class).get("laser");
        assertEquals(Rarity.EPIC, rune.item().rarity());
        assertEquals(4, rune.maxRank().getAsInt());
        assertEquals(Set.of(Fit.BOW_LIKE), rune.fits());
        double[] ranges = {15, 30, 60, 200};
        for (int rank = 1; rank <= 4; rank++) {
            assertEquals(
                    ranges[rank - 1],
                    plugin.context().config().runeNumber("laser", "range-" + rank).getAsDouble());
        }
        assertEquals(1, plugin.context().config().runeNumber("laser", "cooldown-seconds").getAsDouble());
        ToolLoadout loadout = plugin.context().get(ToolLoadout.class);
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        assertTrue(loadout.fits(items.create(items.get("test_bow"), 1), rune));
        assertFalse(loadout.fits(items.create(items.get("test_sword"), 1), rune));
    }
}

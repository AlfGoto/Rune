package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.Multishot;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.generator.BlockPopulator;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

/** Barrage: extra shots added to Multishot by Rank, and a curse on Attack Speed applied last. */
class BarrageTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        // MockBukkit SKIPS a test on what it lacks: the player joins before the plugin loads, in a world that has
        // populators (Custom ores).
        WorldMock world = new WorldMock() {
            @Override
            public List<BlockPopulator> getPopulators() {
                return new ArrayList<>();
            }
        };
        server.addWorld(world);
        player = server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
        player.teleport(new Location(world, 0, 65, 0));
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune rune(String id) {
        return plugin.context().get(RuneRegistry.class).get(id);
    }

    private void hold(String item, String runeId, int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack stack = items.create(items.get(item), 1);
        plugin.context().get(ToolLoadout.class).install(stack, rune(runeId), rank);
        player.getInventory().setItemInMainHand(stack);
    }

    private List<Stacking.Source> sources() {
        return plugin.context().get(ActiveEffects.class).tool(player);
    }

    @Test
    void cursedRuneForBowLikeWeapons() {
        assertEquals(Rarity.CURSED, rune(BarrageModule.ID).rarity());
        assertEquals(3, rune(BarrageModule.ID).maxRank().orElseThrow());
        assertEquals(Set.of(Fit.BOW_LIKE), rune(BarrageModule.ID).fits());
    }

    @Test
    void extraShotsAndPriceByRank() {
        double[] shots = {2, 4, 6};
        double[] speed = {0.54, 0.28, 0.09};
        for (String weapon : List.of("test_bow", "starfall_wand")) {
            for (int rank = 1; rank <= 3; rank++) {
                hold(weapon, BarrageModule.ID, rank);
                assertEquals(shots[rank - 1], Multishot.extra(sources()), weapon);
                assertEquals(speed[rank - 1], AttackSpeed.multiplier(sources()), 1e-9, weapon);
            }
        }
    }

    @Test
    void addsToMultishot() {
        hold("test_bow", BarrageModule.ID, 2);
        List<Stacking.Source> all = new ArrayList<>(sources());
        all.add(new Stacking.Source(Multishot.EFFECT, 3));
        assertEquals(7, Multishot.extra(all));
    }

    @Test
    void theMalusIsAppliedLastAndMultiplies() {
        hold("test_bow", BarrageModule.ID, 2);
        List<Stacking.Source> all = new ArrayList<>(sources());
        all.add(new Stacking.Source(AttackSpeed.EFFECT, 100));
        all.add(new Stacking.Source(AttackSpeed.CURSE, 50));
        // x2 from Runes, then -72% and -50%: they multiply.
        assertEquals(2 * 0.28 * 0.5, AttackSpeed.multiplier(all), 1e-9);
    }
}

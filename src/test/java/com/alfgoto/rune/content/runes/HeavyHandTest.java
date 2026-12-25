package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.Stacking;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.ToolStats;
import com.alfgoto.rune.gameplay.runes.ActiveEffects;
import com.alfgoto.rune.gameplay.runes.Fit;
import com.alfgoto.rune.gameplay.runes.Rune;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import com.alfgoto.rune.gameplay.runes.ToolLoadout;
import com.alfgoto.rune.gameplay.weapons.AttackSpeed;
import com.alfgoto.rune.gameplay.weapons.WeaponCopies;
import com.alfgoto.rune.gameplay.weapons.WeaponDamage;
import com.alfgoto.rune.gameplay.weapons.WeaponStats;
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

/** Heavy Hand: damage % and Attack Speed curse by Rank, on the weapon and on its copies. */
class HeavyHandTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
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

    private Rune rune() {
        return plugin.context().get(RuneRegistry.class).get(HeavyHandModule.ID);
    }

    private ItemStack hold(int rank) {
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ItemStack stack = items.create(items.get("test_sword"), 1);
        plugin.context().get(ToolLoadout.class).install(stack, rune(), rank);
        player.getInventory().setItemInMainHand(stack);
        return stack;
    }

    private List<Stacking.Source> sources() {
        return plugin.context().get(ActiveEffects.class).tool(player);
    }

    @Test
    void cursedRuneForSwords() {
        assertEquals(Rarity.CURSED, rune().rarity());
        assertEquals(3, rune().maxRank().orElseThrow());
        assertEquals(Set.of(Fit.SWORD_LIKE), rune().fits());
    }

    @Test
    void damageAndAttackSpeedByRank() {
        double[] damage = {1.6, 2.2, 2.8};
        double[] speed = {0.85, 0.7, 0.55};
        for (int rank = 1; rank <= 3; rank++) {
            hold(rank);
            assertEquals(damage[rank - 1], WeaponDamage.apply(1, sources()), 1e-9);
            assertEquals(speed[rank - 1], AttackSpeed.multiplier(sources()), 1e-9);
        }
    }

    @Test
    void theCopyOfTheWeaponFollows() {
        ItemStack stack = hold(3);
        var copies = plugin.context().get(WeaponCopies.class);
        var copy = copies.copyOf(stack, sources()).orElseThrow();
        assertTrue(copy.sources().stream().anyMatch(s -> s.effectId().equals(AttackSpeed.CURSE)));
        assertEquals(2.8, WeaponDamage.apply(1, copy.sources()), 1e-9);
    }

    @Test
    void theCurseIsAppliedLastAndMultiplies() {
        hold(2); // -30%
        List<Stacking.Source> all = new ArrayList<>(sources());
        all.add(new Stacking.Source(AttackSpeed.EFFECT, 100));
        // x2 from the bonus, then x0.7 from the curse.
        assertEquals(1.4, AttackSpeed.multiplier(all), 1e-9);
        all.add(new Stacking.Source(AttackSpeed.CURSE, 50));
        assertEquals(0.7, AttackSpeed.multiplier(all), 1e-9);
        ItemRegistry items = plugin.context().get(ItemRegistry.class);
        ToolStats base = items.toolStats(items.get("test_sword")).orElseThrow();
        assertEquals(base.attackSpeed() * 0.7, WeaponStats.of(base, all).attackSpeed(), 1e-9);
    }
}

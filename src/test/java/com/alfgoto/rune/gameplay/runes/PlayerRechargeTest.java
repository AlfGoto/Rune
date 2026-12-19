package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.storage.PdcPlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** D5: Recharge is a Player Rune. It shortens every cooldown started for the player, whatever the tool. */
class PlayerRechargeTest {

    private ServerMock server;
    private Rune recharge;
    private PlayerLoadout loadout;
    private CooldownService service;
    private Player player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        RunePlugin plugin = MockBukkit.load(RunePlugin.class);
        ItemRegistry items = new ItemRegistry(plugin, ToolConfig.defaults());
        RuneRegistry runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        JobProgress progress = new JobProgress(
                new PdcPlayerStorage(plugin), new LevelCurve(50, 1.3), new LevelCurve(200, 1.3));
        loadout = new PlayerLoadout(
                new PdcPlayerStorage(plugin), runes, new PlayerCapacity(RuneConfig.defaults()), progress);
        recharge = runes.register(new Rune(
                new RuneItem("recharge", Rarity.COMMON, Material.PAPER, "test_rune"),
                Effect.named(Cooldowns.EFFECT_ID).with(8, 8, 5),
                Set.of(Fit.PLAYER)));
        service = new CooldownService(p -> loadout.total(p.getUniqueId(), Cooldowns.EFFECT_ID), () -> 1_000_000L);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void rechargeFitsThePlayerOnly() {
        assertEquals(Set.of(Fit.PLAYER), recharge.fits());
    }

    @Test
    void everyCooldownKeyIsShorterWithRechargeOnThePlayer() {
        assertEquals(20, service.start(player, "great_dig", 20), 1e-9);
        assertEquals(ToolLoadout.Result.INSTALLED, loadout.install(player.getUniqueId(), recharge, 5));
        // Active Runes of any tool and click Traits all go through start(player, key, seconds).
        assertEquals(12, service.start(player, "great_dig", 20), 1e-9);
        assertEquals(12, service.start(player, "timber", 20), 1e-9);
        assertEquals(12, service.start(player, "trait:fang_line", 20), 1e-9);
        assertEquals(12, service.remaining(player.getUniqueId(), "trait:fang_line"), 1e-9);
        assertEquals(12, service.remaining(player.getUniqueId(), "timber"), 1e-9);
    }
}

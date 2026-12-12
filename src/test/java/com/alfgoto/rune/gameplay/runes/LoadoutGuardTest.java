package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.config.ToolConfig;
import com.alfgoto.rune.gameplay.effects.Effect;
import com.alfgoto.rune.gameplay.effects.EffectTriggers;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.alfgoto.rune.gameplay.jobs.JobProgress;
import com.alfgoto.rune.gameplay.jobs.LevelCurve;
import com.alfgoto.rune.gameplay.runes.ToolLoadout.Result;
import com.alfgoto.rune.storage.PdcPlayerStorage;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class LoadoutGuardTest {

    private ServerMock server;
    private RunePlugin plugin;
    private RuneRegistry runes;
    private LoadoutGuards guards;
    private PlayerLoadout loadout;
    private PlayerMock player;
    private final List<LoadoutChange> changes = new ArrayList<>();

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        PlayerStorage storage = new PdcPlayerStorage(plugin);
        ItemRegistry items = new ItemRegistry(plugin, ToolConfig.defaults());
        runes = new RuneRegistry(plugin, items, new CapacityCost(RuneConfig.defaults()));
        JobProgress progress = new JobProgress(storage, new LevelCurve(50, 1.3), new LevelCurve(200, 1.3));
        guards = new LoadoutGuards();
        loadout = new PlayerLoadout(
                storage, runes, new PlayerCapacity(RuneConfig.defaults()), progress, guards);
        player = server.addPlayer();
        server.getPluginManager().registerEvents(new Listener() {
            @EventHandler
            void on(LoadoutChangeEvent event) {
                changes.add(event.change());
            }
        }, plugin);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private Rune passive() {
        Effect<?> effect = Effect.builder("guarded", EffectTriggers.BLOCK_BREAK).does(context -> {});
        return runes.register(new Rune(
                new RuneItem("guarded", Rarity.COMMON, Material.PAPER, "test_rune"),
                effect.with(10, 10),
                Set.of(Fit.PLAYER)));
    }

    @Test
    void theEventFiresOnInstallAndUninstall() {
        Rune rune = passive();

        assertEquals(Result.INSTALLED, loadout.install(player.getUniqueId(), rune, 1));
        assertEquals(1, changes.size());
        assertTrue(changes.get(0).isInstall());

        loadout.uninstall(player.getUniqueId(), 1);
        assertEquals(2, changes.size());
        assertTrue(changes.get(1).isUninstall());
    }

    @Test
    void aGuardThatRefusesKeepsTheRuneInstalled() {
        Rune rune = passive();
        loadout.install(player.getUniqueId(), rune, 1);
        changes.clear();
        Component message = Component.text("Empty the chest first.");
        guards.register(change -> Optional.of(message));

        LoadoutRemoval result = loadout.tryUninstall(player.getUniqueId(), 1);

        assertEquals(Optional.of(message), result.refusal());
        assertTrue(result.removed().isEmpty());
        assertTrue(loadout.uninstall(player.getUniqueId(), 1).isEmpty());
        assertEquals(1, loadout.installed(player.getUniqueId()).size());
        assertTrue(changes.isEmpty());
    }
}

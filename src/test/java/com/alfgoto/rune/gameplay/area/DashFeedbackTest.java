package com.alfgoto.rune.gameplay.area;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

/** Every dash fires one EffectUsedEvent with its own effect id (Ore Dash, Dig Dash, Tree Dash feedback). */
class DashFeedbackTest {

    private ServerMock server;
    private RunePlugin plugin;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        server.addPlayer();
        plugin = MockBukkit.load(RunePlugin.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void eachDashFiresOneEffectUsedEventWithItsId() {
        var seen = new ArrayList<EffectUsedEvent>();
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void on(EffectUsedEvent event) {
                                seen.add(event);
                            }
                        },
                        plugin);
        var world = server.addSimpleWorld("dash_feedback");
        var player = server.addPlayer();
        player.teleport(world.getBlockAt(0, 10, 0).getLocation());
        var block = world.getBlockAt(5, 10, 0);
        block.setType(Material.STONE);

        for (String id : List.of("ore_dash", "dig_dash", "tree_dash")) {
            Dash.dash(player, id, block, 0.3, 2.0, 0.4);
        }

        assertEquals(3, seen.size());
        assertEquals("ore_dash", seen.get(0).effectId());
        assertEquals("dig_dash", seen.get(1).effectId());
        assertEquals("tree_dash", seen.get(2).effectId());
    }
}

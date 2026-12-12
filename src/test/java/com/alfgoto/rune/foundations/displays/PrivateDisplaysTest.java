package com.alfgoto.rune.foundations.displays;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Pig;
import org.bukkit.entity.TextDisplay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PrivateDisplaysTest {

    private ServerMock server;
    private RunePlugin plugin;
    private PlayerMock player;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(RunePlugin.class);
        player = server.addPlayer();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private PrivateDisplays displays() {
        return plugin.context().get(PrivateDisplays.class);
    }

    private void showBoth() {
        displays().showBlock(player, player.getLocation(), Material.STONE.createBlockData(), d -> {});
        displays().showText(player, player.getLocation(), Component.text("hi"), d -> {});
    }

    private int total() {
        return player.getWorld().getEntitiesByClass(BlockDisplay.class).size()
                + player.getWorld().getEntitiesByClass(TextDisplay.class).size();
    }

    @Test
    void displaysAreRemovedWhenPlayerLeaves() {
        showBoth();
        assertEquals(2, total());
        player.disconnect();
        assertEquals(0, total());
    }

    @Test
    void displaysAreRemovedOnPluginStop() {
        showBoth();
        server.getPluginManager().disablePlugin(plugin);
        assertEquals(0, total());
    }

    @Test
    void removeTwiceIsSafe() {
        var shown = displays().showBlock(player, player.getLocation(), Material.STONE.createBlockData(), d -> {});
        shown.remove();
        shown.remove();
        assertEquals(0, total());
        assertEquals(0, displays().count(player.getUniqueId()));
    }

    @Test
    void textRidesAnEntity() {
        Pig pig = player.getWorld().spawn(player.getLocation(), Pig.class);
        var shown = displays().showTextOn(player, pig, Component.text("20"), d -> {});
        assertEquals(1, pig.getPassengers().size());
        shown.remove();
        assertEquals(0, total());
    }
}

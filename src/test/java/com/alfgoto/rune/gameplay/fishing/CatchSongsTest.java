package com.alfgoto.rune.gameplay.fishing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.gameplay.effects.EffectUsedEvent;
import com.alfgoto.rune.gameplay.rewards.Drop;
import com.alfgoto.rune.text.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.FishHookMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

class CatchSongsTest {

    private final CatchSongs songs = new CatchSongs(8);
    private final List<String> played = new ArrayList<>();

    private ServerMock server;
    private PlayerMock player;
    private FishHookMock hook;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
        WorldMock world = server.addSimpleWorld("sea");
        player = server.addPlayer();
        hook = new FishHookMock(server, UUID.randomUUID());
        hook.setLocation(new Location(world, 0, 64, 0));
        server.getPluginManager()
                .registerEvents(
                        new Listener() {
                            @EventHandler
                            public void onEffect(EffectUsedEvent event) {
                                played.add(event.effectId());
                            }
                        },
                        MockBukkit.createMockPlugin());
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private void fish(PlayerFishEvent.State state) {
        songs.onFish(new PlayerFishEvent(player, null, hook, EquipmentSlot.HAND, state));
    }

    private void ticks(int count) {
        for (int i = 0; i < count; i++) {
            songs.beat(player);
        }
    }

    private FishingCatchEvent catchOf(Rarity rarity) {
        Drop drop = new Drop() {
            @Override
            public Component describe() {
                return Component.empty();
            }

            @Override
            public Rarity rarity() {
                return rarity;
            }

            @Override
            public void give(Player target) {}
        };
        return new FishingCatchEvent(player, drop, hook.getLocation());
    }

    @Test
    void theBiteSongRepeatsWhileTheFishBites() {
        fish(PlayerFishEvent.State.BITE);
        assertEquals(1, played.size());
        ticks(7);
        assertEquals(1, played.size());
        ticks(17);
        assertEquals(List.of("fishing_bite", "fishing_bite", "fishing_bite", "fishing_bite"), played);
    }

    @Test
    void itStopsWhenTheBiteEnds() {
        for (PlayerFishEvent.State end : List.of(
                PlayerFishEvent.State.FAILED_ATTEMPT,
                PlayerFishEvent.State.CAUGHT_FISH,
                PlayerFishEvent.State.REEL_IN)) {
            fish(PlayerFishEvent.State.BITE);
            fish(end);
            played.clear();
            ticks(40);
            assertEquals(List.of(), played, end.name());
        }
    }

    @Test
    void itStopsWhenTheLineIsGone() {
        fish(PlayerFishEvent.State.BITE);
        hook.remove();
        played.clear();
        ticks(40);
        assertEquals(List.of(), played);
    }

    @Test
    void severalCatchesAtOncePlayOnlyTheBestSong() {
        songs.onCatch(catchOf(Rarity.COMMON));
        songs.onCatch(catchOf(Rarity.EPIC));
        songs.onCatch(catchOf(Rarity.RARE));
        ticks(3);
        assertEquals(List.of("fishing_catch_epic"), played);
    }
}

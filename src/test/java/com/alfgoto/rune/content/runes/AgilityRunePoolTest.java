package com.alfgoto.rune.content.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.runes.RuneRegistry;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The Runes an Agility Rune Cache leans towards (docs/jobs/agility.md, "Runes"). */
class AgilityRunePoolTest {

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

    @Test
    void theMovementRunesAreAgilityRunes() {
        RuneRegistry runes = plugin.context().get(RuneRegistry.class);
        List<String> movement = List.of(
                "dash",
                "auto_step",
                "moon_jump",
                "ground_slam",
                "dive_bomb",
                "elytra",
                "double_jump",
                "swiftness",
                "feather_falling",
                "soul_speed",
                "depth_strider",
                "swift_sneak",
                "frost_walker");

        // Only checked for these: a Rune built later sets its Job itself, with no edit here.
        List<String> found = runes.obtainable().stream()
                .filter(rune -> rune.job().filter(job -> job.id().equals("agility")).isPresent())
                .map(rune -> rune.item().id())
                .filter(movement::contains)
                .toList();

        assertEquals(movement.stream().sorted().toList(), found.stream().sorted().toList());
    }
}

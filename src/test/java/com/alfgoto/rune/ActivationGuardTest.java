package com.alfgoto.rune;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Guard of docs/services/activations.md: an active effect never starts, checks or echoes a cooldown itself, it goes
 * through {@code Activations}. A source scan: any call of {@code CooldownService} or {@code Echoes} outside the
 * allow-list fails.
 */
class ActivationGuardTest {

    private static final Path MAIN = Path.of("src/main/java/com/alfgoto/rune");

    /** A call of the cooldown or echo methods, on a variable named like the service ({@code cooldowns}, {@code echoes}). */
    private static final Pattern CALL = Pattern.compile(
            "\\b\\w*([cC]ooldown|[eE]cho)\\w*\\s*\\.\\s*(start|remaining|blocked|sweep|fired|tick)\\(");

    /** File name to the reason it may call the services. Not an active effect, or the service itself. */
    private static final Map<String, String> ALLOWED = Map.ofEntries(
            Map.entry("Activations.java", "the pipeline itself"),
            Map.entry("CooldownService.java", "the service itself"),
            Map.entry("Echoes.java", "the service itself"),
            Map.entry("EchoesModule.java", "runs the Echo timer on the Heartbeat"),
            Map.entry("HeartbeatModule.java", "sweeps the ended cooldowns on the Heartbeat"),
            Map.entry("WandListener.java", "a shot, not an active effect"),
            Map.entry("LaserRuneModule.java", "a shot, not an active effect"),
            Map.entry("BoomerangModule.java", "the sword throw is an attack, not an active effect"),
            Map.entry("BloodPrice.java", "the 0.5 s gap between two paid inputs, not an active effect"),
            Map.entry("AllayGather.java", "an Allay Rune, not an active effect"),
            Map.entry("AllayMedicModule.java", "an Allay Rune, not an active effect"),
            Map.entry("FeralAllayModule.java", "an Allay Rune, not an active effect"));

    @Test
    void noActiveEffectGoesAroundTheActivationsPipeline() throws IOException {
        List<String> offenders;
        try (Stream<Path> files = Files.walk(MAIN)) {
            offenders = files.filter(path -> path.toString().endsWith(".java"))
                    .filter(path -> !ALLOWED.containsKey(path.getFileName().toString()))
                    .filter(path -> callsTheServices(read(path)))
                    .map(path -> MAIN.relativize(path).toString())
                    .toList();
        }
        assertEquals(
                List.of(),
                offenders,
                "These classes call CooldownService or Echoes. Go through Activations (docs/services/activations.md),"
                        + " or add the class to ALLOWED with the reason it is not an active effect.");
    }

    @Test
    void theAllowListHasNoStaleLine() throws IOException {
        try (Stream<Path> files = Files.walk(MAIN)) {
            List<String> names = files.map(path -> path.getFileName().toString()).toList();
            ALLOWED.keySet().forEach(name -> assertTrue(names.contains(name), name + " no longer exists"));
        }
    }

    @Test
    void theScanSeesAListenerThatStartsItsOwnCooldown() {
        assertTrue(callsTheServices("cooldowns.start(player, ID, 5);"));
        assertTrue(callsTheServices("if (cooldowns.blocked(player, ID, item)) return;"));
        assertTrue(callsTheServices("echoes.fired(player, running, again);"));
        assertFalse(callsTheServices("activations.ended(player, ID, 5);"));
        assertFalse(callsTheServices("// cooldowns are started by Activations"));
    }

    private static boolean callsTheServices(String source) {
        return source.lines()
                .map(String::strip)
                .filter(line -> !line.startsWith("//") && !line.startsWith("*") && !line.startsWith("/*"))
                .anyMatch(line -> CALL.matcher(line).find());
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new IllegalStateException(path.toString(), e);
        }
    }
}

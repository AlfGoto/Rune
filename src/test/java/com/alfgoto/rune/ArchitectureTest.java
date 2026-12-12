package com.alfgoto.rune;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * ADR 0003 dependency rule: Content → Gameplay → Foundations, nothing depends on Visuals.
 *
 * <p>Plain source scan: any mention of a forbidden package (import or fully qualified name) in a
 * forbidden family fails the test.
 */
class ArchitectureTest {

    private static final String BASE = "com.alfgoto.rune.";
    private static final Path MAIN = Path.of("src/main/java/com/alfgoto/rune");

    @Test
    void foundationsDoNotDependOnGameplayContentOrVisuals() throws IOException {
        assertNoDependency(
                List.of("foundations", "storage", "text"), "gameplay", "content", "visuals");
    }

    @Test
    void gameplayDoesNotDependOnContentOrVisuals() throws IOException {
        assertNoDependency(List.of("gameplay", "overrides"), "content", "visuals");
    }

    @Test
    void contentDoesNotDependOnVisuals() throws IOException {
        assertNoDependency(List.of("content"), "visuals");
    }

    private static void assertNoDependency(List<String> families, String... forbidden)
            throws IOException {
        List<String> violations = new ArrayList<>();
        for (String family : families) {
            Path root = MAIN.resolve(family);
            assertTrue(Files.isDirectory(root), "Source folder not found: " + root.toAbsolutePath());
            try (Stream<Path> files = Files.walk(root)) {
                for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                    List<String> lines = Files.readAllLines(file);
                    for (int i = 0; i < lines.size(); i++) {
                        for (String target : forbidden) {
                            if (lines.get(i).contains(BASE + target + ".")) {
                                violations.add(
                                        file + ":" + (i + 1) + " uses " + target + " (" + family
                                                + " must not)");
                            }
                        }
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), "ADR 0003 violated:\n" + String.join("\n", violations));
    }
}

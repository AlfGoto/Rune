package com.alfgoto.rune.gameplay.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Paper throws "Direct entity must be set if causing entity is set" when a damage source names only its causing
 * entity: the damage is never dealt. MockBukkit accepts it, so only the source code can show the mistake.
 */
class DamageSourceRuleTest {

    @Test
    void everyDamageSourceWithACausingEntityAlsoHasADirectEntity() throws IOException {
        List<String> wrong = new ArrayList<>();
        int found = 0;
        try (var files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                String code = Files.readString(file);
                for (int at = code.indexOf(".withCausingEntity("); at >= 0; at = code.indexOf(".withCausingEntity(", at + 1)) {
                    found++;
                    if (!code.substring(at, code.indexOf(';', at)).contains(".withDirectEntity(")) {
                        wrong.add(file.getFileName().toString());
                    }
                }
            }
        }
        assertFalse(found == 0, "no damage source found: is the source folder right?");
        assertEquals(List.of(), wrong);
    }
}

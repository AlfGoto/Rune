package com.alfgoto.rune.build;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class ConfigMergeTest {

    private static Map<String, String> files(String... namesAndContents) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i < namesAndContents.length; i += 2) {
            m.put(namesAndContents[i], namesAndContents[i + 1]);
        }
        return m;
    }

    private static YamlConfiguration load(String yaml) {
        return YamlConfiguration.loadConfiguration(new StringReader(yaml));
    }

    @Test
    void differentTopLevelSectionsAreKeptWithComments() {
        String out = ConfigMerge.merge(files("a.yml", "a:\n  # about x\n  x: 1\n", "b.yml", "b:\n  y: 2\n"));
        assertTrue(out.contains("# about x"));
        assertEquals(1, load(out).getInt("a.x"));
        assertEquals(2, load(out).getInt("b.y"));
    }

    @Test
    void sharedSectionIsMerged() {
        String out = ConfigMerge.merge(files(
                "a.yml", "runes:\n  fortune:\n    base: 15\n",
                "b.yml", "runes:\n  smelt:\n    base: 25\n"));
        assertEquals(15, load(out).getInt("runes.fortune.base"));
        assertEquals(25, load(out).getInt("runes.smelt.base"));
    }

    @Test
    void sameTopLevelValueInTwoFilesFails() {
        assertThrows(IllegalArgumentException.class,
                () -> ConfigMerge.merge(files("a.yml", "x: 1\n", "b.yml", "x: 2\n")));
    }

    @Test
    void sameNestedKeyInTwoFilesFails() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> ConfigMerge.merge(files(
                "a.yml", "runes:\n  fortune:\n    base: 1\n",
                "b.yml", "runes:\n  fortune:\n    base: 2\n")));
        assertTrue(e.getMessage().contains("runes.fortune.base"), e.getMessage());
    }

    @Test
    void sameKeyTwiceInOneFileFails() {
        assertThrows(IllegalArgumentException.class,
                () -> ConfigMerge.merge(files("a.yml", "a:\n  x: 1\n  x: 2\n")));
        assertThrows(IllegalArgumentException.class,
                () -> ConfigMerge.merge(files("a.yml", "a:\n  x: 1\na:\n  y: 2\n")));
    }

    @Test
    void listsStayUnderTheirKey() {
        String out = ConfigMerge.merge(files("a.yml", "loot:\n  - {item: a, chance: 0.1}\n  - {item: b, chance: 0.2}\n"));
        assertEquals(2, load(out).getMapList("loot").size());
    }

    @Test
    void shippedFragmentsMergeWithoutDuplicates() throws IOException {
        Map<String, String> files = new TreeMap<>();
        try (Stream<Path> list = Files.list(Path.of("src/main/resources/config"))) {
            for (Path p : (Iterable<Path>) list.filter(f -> f.toString().endsWith(".yml"))::iterator) {
                files.put(p.getFileName().toString(), Files.readString(p));
            }
        }
        assertFalse(files.isEmpty());
        YamlConfiguration merged = load(ConfigMerge.merge(files));
        // Not a count of sections: every new Rune adds a file under the same 'runes' section.
        files.forEach((name, content) ->
                assertTrue(merged.getKeys(true).containsAll(load(content).getKeys(true)), name));
    }
}

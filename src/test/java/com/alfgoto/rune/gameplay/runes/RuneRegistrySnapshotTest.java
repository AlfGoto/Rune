package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.command.DebugCommand;
import com.alfgoto.rune.command.RuneCommand;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.ModuleLoader;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.storage.PdcPlayerStorage;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.wiki.WikiExport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/**
 * Every Rune of the real registry (shipped config.yml), as text: id, Rarity, Fits, values per Rank, cooldown,
 * description values and Capacity Cost. A refactor of how Runes are registered must not change a line
 * (audit F11). When a Rune is added or tuned on purpose, delete {@code rune-registry-snapshot.txt}: the test
 * writes it again and fails once.
 *
 * <p>Tagged {@code everything-enabled}: it runs in its own JVM, see build.gradle.kts.
 */
@Tag("everything-enabled")
class RuneRegistrySnapshotTest {

    private static final Path SNAPSHOT = Path.of("src/test/resources/rune-registry-snapshot.txt");

    @Test
    void theRegistryIsTheSameAsTheSnapshot() throws Exception {
        MockBukkit.mock();
        String actual;
        try {
            actual = snapshot(enableEverything());
        } finally {
            MockBukkit.unmock();
        }
        if (!Files.exists(SNAPSHOT)) {
            Files.createDirectories(SNAPSHOT.getParent());
            Files.writeString(SNAPSHOT, actual);
            throw new AssertionError("Snapshot did not exist: written to " + SNAPSHOT + ". Run the test again.");
        }
        // Registration order is not part of the snapshot: compare the sorted lines.
        assertEquals(sorted(Files.readString(SNAPSHOT)), sorted(actual));
    }

    private static List<String> sorted(String text) {
        return text.lines().sorted().toList();
    }

    private static String snapshot(RuneRegistry registry) {
        List<String> lines = new ArrayList<>();
        for (Rune rune : registry.all()) {
            StringBuilder line = new StringBuilder();
            line.append(rune.id()).append(" | ").append(rune.rarity());
            line.append(" | fits=").append(rune.fits());
            line.append(" | effect=").append(rune.effect().effect().id());
            line.append(" | trigger=").append(rune.effect().effect().trigger().getClass().getSimpleName());
            line.append(" | max=").append(rune.maxRank().isPresent() ? rune.maxRank().getAsInt() : "none");
            line.append(" | active=").append(rune.isActive());
            for (int rank = 1; rank <= 4; rank++) {
                if (!rune.allowsRank(rank)) {
                    break;
                }
                line.append(" | r").append(rank).append("=").append(rune.effect().valueAt(rank));
                line.append(" cost=").append(registry.capacityCost(rune, rank));
                if (rune.isActive()) {
                    line.append(" cd=").append(rune.cooldownSeconds(rank));
                }
                var values = rune.descriptionValues(rank);
                for (String name : new TreeSet<>(values.keySet())) {
                    line.append(" ").append(name).append(":").append(values.get(name));
                }
            }
            lines.add(line.toString());
        }
        return String.join("\n", lines) + "\n";
    }

    private static RuneRegistry enableEverything() throws Exception {
        YamlConfiguration config = WikiExport.defaultConfig();
        JavaPlugin plugin = MockBukkit.createMockPlugin("Rune");
        RuneConfig runeConfig = RuneConfig.load(config, Logger.getAnonymousLogger());
        RuneCommand command = new RuneCommand(List.of());
        DebugCommand debug = new DebugCommand();
        command.register(debug);
        RuneContext ctx = new RuneContext(plugin, runeConfig, command, debug);
        ctx.provide(PlayerStorage.class, new PdcPlayerStorage(plugin));
        for (RuneModule module : ModuleLoader.load(RuneRegistrySnapshotTest.class.getClassLoader())) {
            module.enable(ctx);
        }
        RuneRegistry registry = ctx.get(RuneRegistry.class);
        assertTrue(registry.all().size() > 10, "the registry should hold the shipped Runes");
        return registry;
    }
}

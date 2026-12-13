package com.alfgoto.rune.gameplay.runes;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.command.DebugCommand;
import com.alfgoto.rune.command.RuneCommand;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.ModuleLoader;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.storage.PdcPlayerStorage;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.LangFiles;
import com.alfgoto.rune.visuals.lore.LoreLines;
import com.alfgoto.rune.wiki.WikiExport;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/**
 * A Rune can never ship without a description: it runs over the real registries (every module enabled with
 * the shipped config.yml, like the wiki export). A Rune added later without a {@code .desc} key fails here.
 *
 * <p>Tagged {@code everything-enabled}: it runs in the {@code testEverythingEnabled} task (see build.gradle.kts),
 * in its own JVM, because enabling every module leaves MockBukkit state that breaks other tests.
 */
@Tag("everything-enabled")
class RuneDescriptionCoverageTest {

    /** The most lines a description may need after wrapping. */
    private static final int MAX_LINES = 2;

    @Test
    void everyRuneHasADescriptionInEveryLanguageThatFitsInTwoLines() throws Exception {
        List<String> problems = new ArrayList<>();
        MockBukkit.mock();
        try {
            RuneRegistry registry = enableEverything();
            int checked = 0;
            for (Rune rune : registry.all()) {
                if (rune.isTest()) {
                    continue;
                }
                checked++;
                for (String language : LangFiles.LANGUAGES) {
                    check(rune, language, LangFiles.merged(language), problems);
                }
            }
            assertTrue(checked > 0, "no Rune was registered");
        } finally {
            MockBukkit.unmock();
        }
        assertTrue(problems.isEmpty(), "Rune description problems:\n" + String.join("\n", problems));
    }

    private static void check(Rune rune, String language, JsonObject lang, List<String> problems) {
        check(rune, language, lang, problems, rune.descriptionKey());
        rune.toggleDescriptionKey().ifPresent(key -> check(rune, language, lang, problems, key));
    }

    private static void check(Rune rune, String language, JsonObject lang, List<String> problems, String key) {
        if (!lang.has(key)) {
            problems.add(language + ": Rune '" + rune.id() + "' has no description, add the lang key '" + key + "'");
            return;
        }
        String template = lang.get(key).getAsString();
        for (String name : LoreLines.placeholders(template)) {
            if (!rune.descriptionNames().contains(name)) {
                problems.add(language + ": '" + key + "' uses {" + name + "} but Rune '" + rune.id()
                        + "' provides " + rune.descriptionNames());
            }
        }
        String measured = template;
        if (rune.descriptionTarget().isPresent()) {
            String targetKey = rune.descriptionTarget().get();
            if (!lang.has(targetKey)) {
                problems.add(language + ": Rune '" + rune.id() + "' needs the lang key '" + targetKey + "'");
                return;
            }
            // Measure with the real target text: it is wider than the sample used to wrap.
            measured = template.replace("{target}", lang.get(targetKey).getAsString());
        }
        int lines = LoreLines.linesNeeded(measured);
        if (lines > MAX_LINES) {
            problems.add(language + ": the description of '" + rune.id() + "' needs " + lines
                    + " lines (the most is " + MAX_LINES + "): " + measured);
        }
        assertFalse(measured.isBlank(), key + " is empty");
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
        for (RuneModule module : ModuleLoader.load(RuneDescriptionCoverageTest.class.getClassLoader())) {
            module.enable(ctx);
        }
        return ctx.get(RuneRegistry.class);
    }
}

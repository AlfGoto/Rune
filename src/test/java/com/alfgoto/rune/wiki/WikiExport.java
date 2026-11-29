package com.alfgoto.rune.wiki;

import com.alfgoto.rune.command.DebugCommand;
import com.alfgoto.rune.command.RuneCommand;
import com.alfgoto.rune.foundations.config.RuneConfig;
import com.alfgoto.rune.foundations.module.ModuleLoader;
import com.alfgoto.rune.foundations.module.RuneContext;
import com.alfgoto.rune.foundations.module.RuneModule;
import com.alfgoto.rune.storage.PdcPlayerStorage;
import com.alfgoto.rune.storage.PlayerStorage;
import com.alfgoto.rune.text.LangFiles;
import com.google.gson.JsonElement;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.TreeMap;
import java.util.logging.Logger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.mockbukkit.mockbukkit.MockBukkit;

/**
 * {@code ./gradlew exportWiki} (ADR 0005): enables every module through {@link ModuleLoader} in a test
 * {@link RuneContext} (MockBukkit), then writes the wiki JSON under {@code wiki/data/}.
 */
public final class WikiExport {

    private WikiExport() {}

    public static void main(String[] args) throws IOException {
        Path target = Path.of(args.length > 0 ? args[0] : "wiki/data");
        Map<String, String> files = render(defaultConfig());
        write(target, files);
        System.out.println("Wiki export: " + files.size() + " files written to " + target);
        // MockBukkit leaves non-daemon threads behind: exit by hand so Gradle does not wait for them.
        System.exit(0);
    }

    /** The config.yml shipped in the plugin, as the plugin loads it. */
    public static YamlConfiguration defaultConfig() throws IOException {
        try (var stream = WikiExport.class.getResourceAsStream("/config.yml")) {
            if (stream == null) {
                throw new IOException("config.yml not found on the classpath");
            }
            return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
    }

    /** Enables every module with {@code config}, runs every exporter, returns each file path under wiki/data mapped to its content. */
    public static Map<String, String> render(YamlConfiguration config) throws IOException {
        MockBukkit.mock();
        try {
            JavaPlugin plugin = MockBukkit.createMockPlugin("Rune");
            RuneConfig runeConfig = RuneConfig.load(config, Logger.getAnonymousLogger());
            RuneCommand command = new RuneCommand(List.of());
            DebugCommand debug = new DebugCommand();
            command.register(debug);
            RuneContext ctx = new RuneContext(plugin, runeConfig, command, debug);
            ctx.provide(PlayerStorage.class, new PdcPlayerStorage(plugin));
            for (RuneModule module : ModuleLoader.load(WikiExport.class.getClassLoader())) {
                module.enable(ctx);
            }

            WikiContext wiki = new WikiContext(ctx, LangFiles.merged("en_us"), version());
            WikiOutput out = new WikiOutput();
            ServiceLoader.load(WikiExporter.class, WikiExport.class.getClassLoader())
                    .stream()
                    .map(ServiceLoader.Provider::get)
                    .sorted(Comparator.comparing(WikiExporter::name))
                    .forEach(exporter -> exporter.export(wiki, out));

            Map<String, String> files = new TreeMap<>();
            for (Map.Entry<String, JsonElement> file : out.files().entrySet()) {
                files.put(file.getKey(), WikiJson.render(file.getValue()));
            }
            return files;
        } finally {
            MockBukkit.unmock();
        }
    }

    private static String version() throws IOException {
        try (var stream = WikiExport.class.getResourceAsStream("/plugin.yml")) {
            if (stream == null) {
                throw new IOException("plugin.yml not found on the classpath");
            }
            return YamlConfiguration.loadConfiguration(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getString("version", "unknown");
        }
    }

    /** Writes the files and removes data files that no exporter writes any more. */
    static void write(Path target, Map<String, String> files) throws IOException {
        if (Files.exists(target)) {
            try (var existing = Files.walk(target)) {
                for (Path path : existing.filter(Files::isRegularFile).toList()) {
                    String relative = target.relativize(path).toString().replace('\\', '/');
                    if (relative.endsWith(".json") && !files.containsKey(relative)) {
                        Files.delete(path);
                    }
                }
            }
        }
        for (Map.Entry<String, String> file : files.entrySet()) {
            Path path = target.resolve(file.getKey());
            Files.createDirectories(path.getParent());
            Files.writeString(path, file.getValue(), StandardCharsets.UTF_8);
        }
    }
}

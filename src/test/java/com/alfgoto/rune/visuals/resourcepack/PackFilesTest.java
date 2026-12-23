package com.alfgoto.rune.visuals.resourcepack;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.alfgoto.rune.RunePlugin;
import com.alfgoto.rune.gameplay.items.ItemRegistry;
import com.alfgoto.rune.gameplay.items.RuneItem;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** The pack only contains files listed in files.txt (built by the packIndex Gradle task): a missing one shows as a checkerboard. */
class PackFilesTest {

    private static final Path PACK_DIR = Path.of("src/main/resources/pack");
    private static final String PREFIX = "rune:";

    @Test
    void everyAssetFileIsListedAndEveryListedFileExists() throws IOException {
        TreeSet<String> listed = new TreeSet<>();
        for (String line : new String(ResourcePackBuilder.resource(ResourcePackBuilder.ASSET_INDEX), StandardCharsets.UTF_8)
                .split("\\R")) {
            if (!line.isBlank()) {
                listed.add(line.strip());
            }
        }
        TreeSet<String> onDisk = new TreeSet<>();
        try (Stream<Path> walk = Files.walk(PACK_DIR.resolve("assets"))) {
            walk.filter(Files::isRegularFile)
                    .forEach(p -> onDisk.add(PACK_DIR.relativize(p).toString().replace('\\', '/')));
        }
        TreeSet<String> notListed = new TreeSet<>(onDisk);
        notListed.removeAll(listed);
        TreeSet<String> notFound = new TreeSet<>(listed);
        notFound.removeAll(onDisk);
        assertTrue(notListed.isEmpty(), "Files in pack/assets but not in the built files.txt (packIndex task): " + notListed);
        assertTrue(notFound.isEmpty(), "Lines of files.txt pointing to a missing file: " + notFound);
    }

    @Test
    void builtZipHasEveryItemModelAndWhatItPointsTo() throws IOException {
        Map<String, String> zip = new HashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(ResourcePackBuilder.buildBytes()))) {
            ZipEntry e;
            while ((e = in.getNextEntry()) != null) {
                zip.put(e.getName(), new String(in.readAllBytes(), StandardCharsets.ISO_8859_1));
            }
        }
        MockBukkit.mock();
        List<String> missing = new ArrayList<>();
        try {
            RunePlugin plugin = MockBukkit.load(RunePlugin.class);
            ItemRegistry items = plugin.context().get(ItemRegistry.class);
            // A vanilla look (the trident) needs no file in the pack.
            for (String model : items.all().stream()
                    .map(RuneItem::model)
                    .filter(name -> !name.startsWith("minecraft:"))
                    .distinct()
                    .toList()) {
                String def = "assets/rune/items/" + model + ".json";
                if (!zip.containsKey(def)) {
                    missing.add(def);
                    continue;
                }
                checkItemDefinition(JsonParser.parseString(zip.get(def)), zip, missing);
            }
        } finally {
            MockBukkit.unmock();
        }
        assertTrue(missing.isEmpty(), "Missing from the built pack: " + new TreeSet<>(missing));
    }

    private static void checkItemDefinition(JsonElement node, Map<String, String> zip, List<String> missing) {
        if (node.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : node.getAsJsonObject().entrySet()) {
                if (entry.getKey().equals("model") && entry.getValue().isJsonPrimitive()) {
                    checkModel(entry.getValue().getAsString(), zip, missing);
                } else {
                    checkItemDefinition(entry.getValue(), zip, missing);
                }
            }
        } else if (node.isJsonArray()) {
            node.getAsJsonArray().forEach(child -> checkItemDefinition(child, zip, missing));
        }
    }

    private static void checkModel(String ref, Map<String, String> zip, List<String> missing) {
        if (!ref.startsWith(PREFIX)) {
            return; // vanilla model
        }
        String path = "assets/rune/models/" + ref.substring(PREFIX.length()) + ".json";
        if (!zip.containsKey(path)) {
            missing.add(path);
            return;
        }
        JsonObject model = JsonParser.parseString(zip.get(path)).getAsJsonObject();
        if (model.has("parent")) {
            checkModel(model.get("parent").getAsString(), zip, missing);
        }
        if (model.has("textures")) {
            for (Map.Entry<String, JsonElement> tex : model.getAsJsonObject("textures").entrySet()) {
                String value = tex.getValue().getAsString();
                if (value.startsWith(PREFIX)) {
                    String png = "assets/rune/textures/" + value.substring(PREFIX.length()) + ".png";
                    if (!zip.containsKey(png)) {
                        missing.add(png);
                    }
                }
            }
        }
    }
}

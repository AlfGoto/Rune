package com.alfgoto.rune.visuals.resourcepack;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Every Blueprint drawing in the pack is complete: its model and ink texture exist and are listed. */
class BlueprintModelsTest {

    private static final String PACK = "/pack/assets/rune/";

    @Test
    void everyBlueprintDrawingHasItsModelAndInk() throws Exception {
        JsonObject model = read(PACK + "items/blueprint.json").getAsJsonObject("model");
        List<String> missing = new ArrayList<>();
        if (model.has("cases")) {
            String listed = new String(
                    getClass().getResourceAsStream("/pack/files.txt").readAllBytes(), StandardCharsets.UTF_8);
            for (var c : model.getAsJsonArray("cases")) {
                String id = c.getAsJsonObject().get("when").getAsString();
                List<String> files =
                        List.of("models/item/blueprint/" + id + ".json", "textures/item/blueprint/ink/" + id + ".png");
                for (String file : files) {
                    if (getClass().getResource(PACK + file) == null || !listed.contains("assets/rune/" + file)) {
                        missing.add(file);
                    }
                }
            }
        }
        assertNotNull(getClass().getResource(PACK + "textures/item/blueprint/paper.png"));
        assertTrue(missing.isEmpty(), "Blueprint drawing files missing or not in files.txt: " + missing);
    }

    private JsonObject read(String path) throws Exception {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}

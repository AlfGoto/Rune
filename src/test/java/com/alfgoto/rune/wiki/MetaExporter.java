package com.alfgoto.rune.wiki;

import com.google.auto.service.AutoService;
import com.google.gson.JsonObject;

/** {@code meta.json}: the plugin version the data was exported from. */
@AutoService(WikiExporter.class)
public final class MetaExporter implements WikiExporter {

    @Override
    public String name() {
        return "meta";
    }

    @Override
    public void export(WikiContext context, WikiOutput out) {
        JsonObject json = new JsonObject();
        json.addProperty("version", context.version());
        out.put("meta.json", json);
    }
}

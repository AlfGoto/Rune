package com.alfgoto.rune.wiki;

import com.alfgoto.rune.foundations.module.RuneContext;
import com.google.gson.JsonObject;

/**
 * What an exporter reads: the enabled {@link RuneContext} (config as loaded, registries) and the merged
 * English lang file.
 */
public record WikiContext(RuneContext rune, JsonObject english, String version) {

    /** The English text of {@code key}, or {@code fallback} when no lang file has it. */
    public String text(String key, String fallback) {
        return english.has(key) ? english.get(key).getAsString() : fallback;
    }
}

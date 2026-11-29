package com.alfgoto.rune.wiki;

import com.google.gson.JsonElement;
import java.util.Map;
import java.util.TreeMap;

/** The files an export writes: path under {@code wiki/data/} to JSON. */
public final class WikiOutput {

    private final Map<String, JsonElement> files = new TreeMap<>();

    /** Adds a file, e.g. {@code put("jobs/mining.json", json)}. Two exporters writing one path is an error. */
    public void put(String path, JsonElement json) {
        if (files.putIfAbsent(path, json) != null) {
            throw new IllegalStateException("Wiki file written twice: " + path);
        }
    }

    public Map<String, JsonElement> files() {
        return files;
    }
}

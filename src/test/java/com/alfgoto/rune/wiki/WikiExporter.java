package com.alfgoto.rune.wiki;

/**
 * Writes one kind of wiki data (ADR 0005). Register with {@code @AutoService(WikiExporter.class)}:
 * adding Runes, gear or Quests later is a new class, no shared file to edit (same spirit as ADR 0004).
 */
public interface WikiExporter {

    /** Short name, for logs and a stable run order. */
    String name();

    /** Adds this exporter's files to {@code out}. Read what the plugin loaded; never parse source. */
    void export(WikiContext context, WikiOutput out);
}

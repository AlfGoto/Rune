package com.alfgoto.rune.gameplay.jobs;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Material;

/**
 * Block → Job Action table. The block decides the Job, never the tool. Content fills it
 * (see {@code content.jobs.CoreBlockActions}); {@link BlockActionListener} reads it.
 */
public final class BlockActions {

    private final Map<Material, BlockAction> actions = new EnumMap<>(Material.class);
    private final Map<String, BlockAction> custom = new HashMap<>();

    /** Sets what breaking {@code material} gives. A block belongs to exactly one Job: a second entry is an error. */
    public void register(Material material, BlockAction action) {
        if (actions.putIfAbsent(material, action) != null) {
            throw new IllegalStateException("Block " + material + " already has a Job Action");
        }
    }

    /**
     * Sets what breaking the Custom Block {@code id} gives (ADR 0006). A Custom Block never falls back to its
     * vanilla disguise's entry (a note block, carrots).
     */
    public void registerCustom(String id, BlockAction action) {
        if (custom.putIfAbsent(id, action) != null) {
            throw new IllegalStateException("Custom Block " + id + " already has a Job Action");
        }
    }

    public Optional<BlockAction> getCustom(String id) {
        return Optional.ofNullable(custom.get(id));
    }

    public Optional<BlockAction> get(Material material) {
        return Optional.ofNullable(actions.get(material));
    }

    /** Every registered block and its Job Action, in material order (read-only). */
    public Map<Material, BlockAction> all() {
        return java.util.Collections.unmodifiableMap(actions);
    }

    public int size() {
        return actions.size();
    }
}

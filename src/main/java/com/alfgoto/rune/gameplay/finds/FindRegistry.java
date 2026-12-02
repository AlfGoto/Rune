package com.alfgoto.rune.gameplay.finds;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;

/** Every Find definition by id. Content modules fill it (ADR 0004). */
public final class FindRegistry {

    private final Map<String, FindDef> finds = new LinkedHashMap<>();

    public void register(FindDef def) {
        if (finds.putIfAbsent(def.id(), def) != null) {
            throw new IllegalStateException("Find '" + def.id() + "' is registered twice");
        }
    }

    public Collection<FindDef> all() {
        return finds.values();
    }

    public boolean isFind(String id) {
        return finds.containsKey(id);
    }

    /** The Finds a block of this type in this biome can drop. */
    public List<FindDef> candidates(Material block, String biome) {
        List<FindDef> result = new ArrayList<>();
        for (FindDef def : finds.values()) {
            if (def.accepts(block, biome)) {
                result.add(def);
            }
        }
        return result;
    }
}

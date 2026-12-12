package com.alfgoto.rune.gameplay.finds;

import java.util.ArrayList;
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

    public boolean isFind(String id) {
        return finds.containsKey(id);
    }

    /** The {@link FindSource#BLOCK} Finds a block of this type in this biome can drop. */
    public List<FindDef> candidates(Material block, String biome, int y) {
        return candidates(FindSource.BLOCK, block, biome, y);
    }

    /** The Finds of this source that a block of this type in this biome can drop. */
    public List<FindDef> candidates(FindSource source, Material block, String biome, int y) {
        List<FindDef> result = new ArrayList<>();
        for (FindDef def : finds.values()) {
            if (def.source() == source && def.accepts(block, biome, y)) {
                result.add(def);
            }
        }
        return result;
    }
}

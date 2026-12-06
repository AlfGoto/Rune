package com.alfgoto.rune.gameplay.customblocks;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.bukkit.Material;

/** The gameplay rules of every Custom Block, by id. Content fills it (ADR 0004). */
public final class CustomBlockRules {

    private final Map<String, SolidRules> solids = new LinkedHashMap<>();
    private final Map<String, CropRules> crops = new LinkedHashMap<>();

    public void addSolid(SolidRules rules) {
        if (solids.putIfAbsent(rules.id(), rules) != null) {
            throw new IllegalStateException("Custom Block '" + rules.id() + "' already has solid rules");
        }
    }

    public void addCrop(CropRules rules) {
        if (crops.putIfAbsent(rules.id(), rules) != null) {
            throw new IllegalStateException("Custom Block '" + rules.id() + "' already has crop rules");
        }
    }

    public Optional<SolidRules> solid(String id) {
        return Optional.ofNullable(solids.get(id));
    }

    public Optional<CropRules> crop(String id) {
        return Optional.ofNullable(crops.get(id));
    }

    /** The solid whose item has this id, if any. */
    public Optional<SolidRules> solidOfItem(String itemId) {
        return solids.values().stream().filter(rules -> rules.itemId().equals(itemId)).findFirst();
    }

    /** The crop planted with this seed item, if any. */
    public Optional<CropRules> cropOfSeed(Material seed) {
        return crops.values().stream().filter(rules -> rules.seed() == seed).findFirst();
    }

    public Collection<SolidRules> solids() {
        return Collections.unmodifiableCollection(solids.values());
    }
}

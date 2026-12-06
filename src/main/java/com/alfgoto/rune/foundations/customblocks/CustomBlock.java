package com.alfgoto.rune.foundations.customblocks;

import java.util.Locale;
import java.util.Objects;
import org.bukkit.Material;
import org.bukkit.block.data.Ageable;

/**
 * A block that does not exist in vanilla (ADR 0006). The client only knows vanilla blocks, so a Custom Block is
 * always a vanilla block in disguise:
 *
 * <ul>
 *   <li>{@link Kind#SOLID}: a note block on a reserved note ({@link ReservedNotes}). The resource pack gives that
 *       note its own model, so it looks like a new block. The note alone says which Custom Block it is: nothing is
 *       stored.
 *   <li>{@link Kind#CROP}: a vanilla crop block (carrots...) with a tag in the chunk's PersistentDataContainer. It
 *       looks like the vanilla crop; Visuals add particles so players can spot it.
 * </ul>
 *
 * @param id lower-case id, also the item id of a solid block's item
 * @param kind solid or crop
 * @param crop the vanilla crop block of a crop ({@link Material#AIR} for a solid)
 * @param note the reserved note of a solid (-1 for a crop)
 */
public record CustomBlock(String id, Kind kind, Material crop, int note) {

    public enum Kind {
        SOLID,
        CROP
    }

    public CustomBlock {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(crop, "crop");
        if (id.isBlank() || !id.equals(id.toLowerCase(Locale.ROOT)) || id.contains(" ")) {
            throw new IllegalArgumentException("Custom Block id must be lower case with no spaces: '" + id + "'");
        }
        if (kind == Kind.SOLID && !ReservedNotes.isReserved(note)) {
            throw new IllegalArgumentException("Solid Custom Block '" + id + "' needs a reserved note ("
                    + ReservedNotes.FIRST + "-" + ReservedNotes.LAST + "), got " + note);
        }
        if (kind == Kind.CROP && !(crop.isBlock() && crop.createBlockData() instanceof Ageable)) {
            throw new IllegalArgumentException("Crop Custom Block '" + id + "' needs a vanilla crop with growth"
                    + " stages, got " + crop);
        }
    }

    /** A full block shown as a note block on {@code note} (one of {@link ReservedNotes}). */
    public static CustomBlock solid(String id, int note) {
        return new CustomBlock(id, Kind.SOLID, Material.AIR, note);
    }

    /** A crop that grows as the vanilla {@code crop} block (e.g. {@link Material#CARROTS}). */
    public static CustomBlock crop(String id, Material crop) {
        return new CustomBlock(id, Kind.CROP, crop, -1);
    }

    public boolean isSolid() {
        return kind == Kind.SOLID;
    }

    public boolean isCrop() {
        return kind == Kind.CROP;
    }
}

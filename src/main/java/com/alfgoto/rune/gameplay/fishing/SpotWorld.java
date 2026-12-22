package com.alfgoto.rune.gameplay.fishing;

import org.bukkit.Material;

/**
 * What the placement rule reads in one world. Only {@link #isLoaded} may be asked about an unloaded column: the other
 * methods must only be called after it said yes, so a Fishing Spot never loads a chunk.
 */
public interface SpotWorld {

    boolean isLoaded(int x, int z);

    /** True when the block holds this liquid (for water: also kelp, seagrass and bubble columns). */
    boolean isLiquid(int x, int y, int z, Material liquid);

    /** True when the block is air. */
    boolean isOpen(int x, int y, int z);

    /** True when this is the Overworld and nothing but air and leaves is above this block (open to the sky). */
    boolean isSurface(int x, int y, int z);

    /** The biome key, e.g. {@code minecraft:ocean}. */
    String biomeAt(int x, int y, int z);
}

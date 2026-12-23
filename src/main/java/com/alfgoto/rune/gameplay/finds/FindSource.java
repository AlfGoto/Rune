package com.alfgoto.rune.gameplay.finds;

/** Where a Find rolls (docs/history/rework-1.1.md, D10 to D13). One source = one kind of event the engine listens to. */
public enum FindSource {
    /** A natural block a player broke (every Excavation Find). */
    BLOCK,
    /** Once per Felled Tree, from the tree's base (the Golden Log). */
    FELLED_TREE,
    /** A leaf block a player broke, and leaves that decay (the Golden Sapling). */
    LEAVES,
    /** A mature crop a player harvested (the golden seeds). */
    HARVEST,
    /**
     * A catch in a Fishing Spot (the Fishing Finds). The engine never rolls it: the fishing loot does, and the
     * {@code chance} of the Find is its weight among the Finds of one catch.
     */
    CATCH
}

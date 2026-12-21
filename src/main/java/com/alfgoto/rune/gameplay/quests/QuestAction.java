package com.alfgoto.rune.gameplay.quests;

/** The kind of action a Quest Type counts. */
public enum QuestAction {
    /** Any Job Action (a {@code JobActionEvent}): a block broken or a kill. The default. */
    BLOCK,
    /** A Felled Tree (see CONTEXT.md). */
    TREE_FELLED,
    /** A tree that grew from a sapling. */
    TREE_GROWN
}

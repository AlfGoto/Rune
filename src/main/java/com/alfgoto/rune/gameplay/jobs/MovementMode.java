package com.alfgoto.rune.gameplay.jobs;

/** How a player moved, for the movement form of {@link JobActionEvent} (docs/jobs/agility.md, "XP"). */
public enum MovementMode {
    /** On foot: walking, sprinting and jumping. */
    WALK,
    /** Ladders, vines and scaffolding. */
    CLIMB,
    /** In water. */
    SWIM
}

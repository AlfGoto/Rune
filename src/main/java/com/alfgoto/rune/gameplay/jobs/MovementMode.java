package com.alfgoto.rune.gameplay.jobs;

/** How a player moved, for the movement form of {@link JobActionEvent} (docs/jobs/agility.md, "XP"). */
public enum MovementMode {
    /** On foot: walking, sprinting and jumping. */
    WALK,
    /** Ladders, vines and scaffolding. */
    CLIMB,
    /** In water. */
    SWIM,
    /** In a boat, on water, ice or land. */
    BOAT,
    /** Steering an animal: horse, camel, pig, strider, Happy Ghast... */
    MOUNT,
    /** Gliding with wings, rockets included. */
    GLIDE
}

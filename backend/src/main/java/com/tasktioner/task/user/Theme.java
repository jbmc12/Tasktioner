package com.tasktioner.task.user;

/** Colour theme the user prefers. Saved in {@code users.theme} as text. */
public enum Theme {
    /** Follow the device or browser setting. */
    SYSTEM,
    /** Always light. */
    LIGHT,
    /** Always dark (the look of the Figma prototype). */
    DARK
}

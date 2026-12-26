package com.leyutek.nibpmonitor.config;

/**
 * Single-value persistence port. Production uses SharedPreferences;
 * tests use in-memory or temporary-file implementations.
 */
public interface ConfigStore {
    /** Returns the stored snapshot text, or null when no snapshot exists. */
    String read();

    /** Writes the whole snapshot and returns true only when persistence succeeded. */
    boolean write(String snapshot);
}

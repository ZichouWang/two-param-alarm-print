package com.leyutek.nibpmonitor.config;

import android.content.SharedPreferences;

/** Production ConfigStore backed by app-private SharedPreferences. */
final class SharedPreferencesConfigStore implements ConfigStore {
    static final String KEY_SNAPSHOT = "app_config_snapshot";
    private final SharedPreferences preferences;

    SharedPreferencesConfigStore(SharedPreferences preferences) {
        this.preferences = preferences;
    }

    @Override
    public String read() {
        return preferences.getString(KEY_SNAPSHOT, null);
    }

    @Override
    public boolean write(String snapshot) {
        // commit() reports whether the write actually succeeded. This is the
        // synchronous choice so callers can show a real error instead of
        // pretending that an async apply() succeeded.
        return preferences.edit().putString(KEY_SNAPSHOT, snapshot).commit();
    }
}

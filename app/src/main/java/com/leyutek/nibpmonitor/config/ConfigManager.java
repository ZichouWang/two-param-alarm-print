package com.leyutek.nibpmonitor.config;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The single public entry point for reading, validating, saving and resetting
 * configuration. Other modules must not read SharedPreferences directly.
 *
 * <p>Typical use:
 * <pre>
 * ConfigManager config = ConfigManager.getInstance(context);
 * AppConfig current = config.getConfig();
 * AppConfig candidate = current.toBuilder().temperatureHighC(37.5).build();
 * ConfigSaveResult result = config.saveConfig(candidate);
 * </pre>
 */
public final class ConfigManager {
    static final String PREFERENCES_NAME = "nibpmonitor_config";
    private static volatile ConfigManager instance;
    private final ConfigRepository repository;

    private ConfigManager(ConfigRepository repository) {
        this.repository = repository;
    }

    public static ConfigManager getInstance(Context context) {
        if (context == null) throw new IllegalArgumentException("context == null");
        if (instance == null) {
            synchronized (ConfigManager.class) {
                if (instance == null) {
                    Context app = context.getApplicationContext();
                    if (app == null) app = context;
                    SharedPreferences preferences = app.getSharedPreferences(
                            PREFERENCES_NAME, Context.MODE_PRIVATE);
                    instance = new ConfigManager(new ConfigRepository(
                            new SharedPreferencesConfigStore(preferences)));
                }
            }
        }
        return instance;
    }

    /** Returns the current immutable snapshot. Never returns null. */
    public AppConfig getConfig() {
        return repository.getConfig();
    }

    /** Validates, encodes and persists a complete snapshot atomically from a caller's view. */
    public ConfigSaveResult saveConfig(AppConfig candidate) {
        return repository.saveConfig(candidate);
    }

    /** Writes the provisional defaults through the same validation path. */
    public ConfigSaveResult resetToDefaults() {
        return repository.resetToDefaults();
    }

    /** Validation is exposed so a configuration page can show field-level errors. */
    public ValidationResult validateConfig(AppConfig candidate) {
        return ConfigValidator.validate(candidate);
    }

    /**
     * Non-null when the most recent initial read had to fall back to defaults
     * or detected missing/invalid persisted fields. Missing fields are reported
     * as a load warning and this text is suitable for UI/logging.
     */
    public String getLastLoadWarning() {
        return repository.getLastLoadWarning();
    }

    // Package-private injection for deterministic unit tests.
    static ConfigManager createForTest(ConfigStore store) {
        return new ConfigManager(new ConfigRepository(store));
    }
}

package com.leyutek.nibpmonitor.config;

import java.util.List;

/**
 * Single in-process owner of the configuration snapshot.
 * All access is synchronized and returns immutable AppConfig instances.
 *
 * <p>If a stored snapshot cannot be decoded or validated, the repository falls
 * back to the defaults and records a warning without writing during the load.
 * The next successful save replaces it. A failed save's best-effort rollback
 * may also write back the fallback defaults if this repository had loaded
 * them after a recovery.
 */
final class ConfigRepository {
    private final ConfigStore store;
    private final AppConfig defaults;
    private boolean loaded;
    private AppConfig cached;
    private String lastLoadWarning;

    ConfigRepository(ConfigStore store) {
        this(store, ConfigDefaults.create());
    }

    ConfigRepository(ConfigStore store, AppConfig defaults) {
        if (store == null) throw new IllegalArgumentException("store == null");
        if (defaults == null) throw new IllegalArgumentException("defaults == null");
        this.store = store;
        this.defaults = defaults;
        this.cached = defaults;
    }

    synchronized AppConfig getConfig() {
        ensureLoaded();
        return cached;
    }

    synchronized ConfigSaveResult saveConfig(AppConfig candidate) {
        ValidationResult validation = ConfigValidator.validate(candidate);
        if (!validation.isValid()) {
            return ConfigSaveResult.validationFailure(validation);
        }
        ensureLoaded();
        AppConfig previous = cached;
        String encoded;
        try {
            encoded = ConfigCodec.encode(candidate);
        } catch (RuntimeException e) {
            return ConfigSaveResult.storageFailure("配置编码失败：" + e.getMessage());
        }
        boolean written;
        try {
            written = store.write(encoded);
        } catch (RuntimeException e) {
            written = false;
        }
        if (!written) {
            restorePreviousAfterFailedWrite(previous);
            return ConfigSaveResult.storageFailure("配置写入失败，原配置保持不变");
        }
        cached = candidate;
        loaded = true;
        lastLoadWarning = null;
        return ConfigSaveResult.success();
    }

    /**
     * Android SharedPreferences updates its in-memory map before the disk write
     * finishes, so commit() == false does not guarantee that other readers of
     * the same store still see the old value. Writing the previous snapshot
     * back is a best-effort repair; the in-process cached value is never
     * replaced after a failed save.
     */
    private void restorePreviousAfterFailedWrite(AppConfig previous) {
        try {
            store.write(ConfigCodec.encode(previous));
        } catch (RuntimeException ignored) {
            // Best effort only; the caller still gets STORAGE_FAILED.
        }
    }

    synchronized ConfigSaveResult resetToDefaults() {
        return saveConfig(defaults);
    }

    synchronized String getLastLoadWarning() {
        ensureLoaded();
        return lastLoadWarning;
    }

    private void ensureLoaded() {
        if (loaded) return;
        String raw = null;
        String warning = null;
        try {
            raw = store.read();
        } catch (RuntimeException e) {
            warning = "读取配置失败，使用默认值：" + e.getMessage();
        }

        AppConfig result = defaults;
        if (warning == null && raw != null) {
            if (raw.trim().length() == 0) {
                warning = "配置快照为空，已回退默认值";
            } else {
                try {
                    result = ConfigCodec.decode(raw);
                    List<String> missing = ConfigCodec.missingFieldKeys(raw);
                    if (!missing.isEmpty()) {
                        warning = "配置快照缺少字段，已按演示默认值补齐：" + join(missing);
                    }
                } catch (ConfigCodec.FormatException e) {
                    warning = "配置读取失败，已回退默认值：" + e.getMessage();
                } catch (RuntimeException e) {
                    warning = "配置读取异常，已回退默认值：" + e.getMessage();
                }
            }
        }
        cached = result;
        loaded = true;
        lastLoadWarning = warning;
    }

    private static String join(List<String> values) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) out.append(", ");
            out.append(values.get(i));
        }
        return out.toString();
    }
}

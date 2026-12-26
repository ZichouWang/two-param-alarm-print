package com.leyutek.nibpmonitor.config;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Encodes one complete configuration snapshot to text and back.
 *
 * <p>The snapshot carries its own schemaVersion and is written as a single value,
 * so a save cannot persist half of the fields. Unknown keys are ignored, while
 * missing known fields fall back to the provisional defaults, and the caller can
 * use {@link #missingFieldKeys(String)} to surface a warning. Invalid or
 * unsupported snapshots raise FormatException so ConfigRepository can fall back
 * to defaults without crashing.
 */
public final class ConfigCodec {
    public static final String KEY_SCHEMA_VERSION = "schemaVersion";
    public static final String KEY_TEMPERATURE_LOW = "temperatureLowC";
    public static final String KEY_TEMPERATURE_HIGH = "temperatureHighC";
    public static final String KEY_SYSTOLIC_GRADE1 = "systolicGrade1MinMmHg";
    public static final String KEY_SYSTOLIC_GRADE2 = "systolicGrade2MinMmHg";
    public static final String KEY_SYSTOLIC_GRADE3 = "systolicGrade3MinMmHg";
    public static final String KEY_DIASTOLIC_GRADE1 = "diastolicGrade1MinMmHg";
    public static final String KEY_DIASTOLIC_GRADE2 = "diastolicGrade2MinMmHg";
    public static final String KEY_DIASTOLIC_GRADE3 = "diastolicGrade3MinMmHg";
    public static final String KEY_PULSE_LOW = "pulseLowBpm";
    public static final String KEY_PULSE_HIGH = "pulseHighBpm";
    public static final String KEY_CONSECUTIVE_ABNORMAL = "consecutiveAbnormalCount";
    public static final String KEY_RETEST_INTERVAL = "retestIntervalMinutes";

    private static final String[] REQUIRED_KEYS = new String[]{
            KEY_TEMPERATURE_LOW, KEY_TEMPERATURE_HIGH,
            KEY_SYSTOLIC_GRADE1, KEY_SYSTOLIC_GRADE2, KEY_SYSTOLIC_GRADE3,
            KEY_DIASTOLIC_GRADE1, KEY_DIASTOLIC_GRADE2, KEY_DIASTOLIC_GRADE3,
            KEY_PULSE_LOW, KEY_PULSE_HIGH, KEY_CONSECUTIVE_ABNORMAL,
            KEY_RETEST_INTERVAL
    };

    private ConfigCodec() {
    }

    public static String encode(AppConfig config) {
        StringBuilder sb = new StringBuilder(512);
        sb.append(KEY_SCHEMA_VERSION).append('=').append(ConfigDefaults.SCHEMA_VERSION).append('\n');
        sb.append(KEY_TEMPERATURE_LOW).append('=').append(Double.toString(config.getTemperatureLowC())).append('\n');
        sb.append(KEY_TEMPERATURE_HIGH).append('=').append(Double.toString(config.getTemperatureHighC())).append('\n');
        sb.append(KEY_SYSTOLIC_GRADE1).append('=').append(config.getSystolicGrade1MinMmHg()).append('\n');
        sb.append(KEY_SYSTOLIC_GRADE2).append('=').append(config.getSystolicGrade2MinMmHg()).append('\n');
        sb.append(KEY_SYSTOLIC_GRADE3).append('=').append(config.getSystolicGrade3MinMmHg()).append('\n');
        sb.append(KEY_DIASTOLIC_GRADE1).append('=').append(config.getDiastolicGrade1MinMmHg()).append('\n');
        sb.append(KEY_DIASTOLIC_GRADE2).append('=').append(config.getDiastolicGrade2MinMmHg()).append('\n');
        sb.append(KEY_DIASTOLIC_GRADE3).append('=').append(config.getDiastolicGrade3MinMmHg()).append('\n');
        sb.append(KEY_PULSE_LOW).append('=').append(config.getPulseLowBpm()).append('\n');
        sb.append(KEY_PULSE_HIGH).append('=').append(config.getPulseHighBpm()).append('\n');
        sb.append(KEY_CONSECUTIVE_ABNORMAL).append('=').append(config.getConsecutiveAbnormalCount()).append('\n');
        sb.append(KEY_RETEST_INTERVAL).append('=').append(config.getRetestIntervalMinutes()).append('\n');
        return sb.toString();
    }

    public static AppConfig decode(String text) throws FormatException {
        if (text == null) throw new FormatException("配置文本为空");
        Map<String, String> values = parseKeyValues(text);
        String versionText = values.get(KEY_SCHEMA_VERSION);
        if (versionText == null) throw new FormatException("缺少 schemaVersion");
        int version;
        try {
            version = Integer.parseInt(versionText.trim());
        } catch (NumberFormatException e) {
            throw new FormatException("schemaVersion 不是整数: " + versionText);
        }
        if (version != ConfigDefaults.SCHEMA_VERSION) {
            throw new FormatException("不支持的配置版本: " + version);
        }

        // Missing fields fall back to defaults for forward-compatible reads.
        AppConfig.Builder builder = AppConfig.builder();
        builder.temperatureLowC(readDouble(values, KEY_TEMPERATURE_LOW, ConfigDefaults.TEMPERATURE_LOW_C));
        builder.temperatureHighC(readDouble(values, KEY_TEMPERATURE_HIGH, ConfigDefaults.TEMPERATURE_HIGH_C));
        builder.systolicGrade1MinMmHg(readInt(values, KEY_SYSTOLIC_GRADE1, ConfigDefaults.SYSTOLIC_GRADE1_MIN_MMHG));
        builder.systolicGrade2MinMmHg(readInt(values, KEY_SYSTOLIC_GRADE2, ConfigDefaults.SYSTOLIC_GRADE2_MIN_MMHG));
        builder.systolicGrade3MinMmHg(readInt(values, KEY_SYSTOLIC_GRADE3, ConfigDefaults.SYSTOLIC_GRADE3_MIN_MMHG));
        builder.diastolicGrade1MinMmHg(readInt(values, KEY_DIASTOLIC_GRADE1, ConfigDefaults.DIASTOLIC_GRADE1_MIN_MMHG));
        builder.diastolicGrade2MinMmHg(readInt(values, KEY_DIASTOLIC_GRADE2, ConfigDefaults.DIASTOLIC_GRADE2_MIN_MMHG));
        builder.diastolicGrade3MinMmHg(readInt(values, KEY_DIASTOLIC_GRADE3, ConfigDefaults.DIASTOLIC_GRADE3_MIN_MMHG));
        builder.pulseLowBpm(readInt(values, KEY_PULSE_LOW, ConfigDefaults.PULSE_LOW_BPM));
        builder.pulseHighBpm(readInt(values, KEY_PULSE_HIGH, ConfigDefaults.PULSE_HIGH_BPM));
        builder.consecutiveAbnormalCount(readInt(values, KEY_CONSECUTIVE_ABNORMAL, ConfigDefaults.CONSECUTIVE_ABNORMAL_COUNT));
        builder.retestIntervalMinutes(readInt(values, KEY_RETEST_INTERVAL, ConfigDefaults.RETEST_INTERVAL_MINUTES));

        AppConfig config = builder.build();
        ValidationResult validation = ConfigValidator.validate(config);
        if (!validation.isValid()) {
            throw new FormatException("配置校验失败: " + validation.getSummary());
        }
        return config;
    }

    /**
     * Returns the known fields that are absent from a snapshot. Call after
     * {@link #decode(String)} succeeds: decode still fills them with defaults,
     * but ConfigRepository turns this list into a visible load warning.
     */
    public static List<String> missingFieldKeys(String text) throws FormatException {
        Map<String, String> values = parseKeyValues(text);
        List<String> missing = new ArrayList<String>();
        for (String key : REQUIRED_KEYS) {
            if (!values.containsKey(key)) missing.add(key);
        }
        return missing;
    }

    private static Map<String, String> parseKeyValues(String text) throws FormatException {
        Map<String, String> values = new HashMap<String, String>();
        String[] lines = text.split("\\r?\\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].trim();
            if (line.length() == 0 || line.startsWith("#")) continue;
            int split = line.indexOf('=');
            if (split <= 0) throw new FormatException("第 " + (i + 1) + " 行不是 key=value: " + line);
            String key = line.substring(0, split).trim();
            String value = line.substring(split + 1).trim();
            values.put(key, value);
        }
        return values;
    }

    private static double readDouble(Map<String, String> values, String key, double fallback)
            throws FormatException {
        String raw = values.get(key);
        if (raw == null) return fallback;
        try {
            return Double.parseDouble(raw);
        } catch (NumberFormatException e) {
            throw new FormatException(key + " 不是数值: " + raw);
        }
    }

    private static int readInt(Map<String, String> values, String key, int fallback)
            throws FormatException {
        String raw = values.get(key);
        if (raw == null) return fallback;
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new FormatException(key + " 不是整数: " + raw);
        }
    }

    /** Raised when a stored snapshot is malformed, invalid, or from an unknown schema. */
    public static final class FormatException extends Exception {
        public FormatException(String message) { super(message); }
    }
}

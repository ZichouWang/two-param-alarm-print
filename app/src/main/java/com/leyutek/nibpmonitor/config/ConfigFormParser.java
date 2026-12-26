package com.leyutek.nibpmonitor.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Translates the text form used by the settings screen to an immutable
 * AppConfig. This is pure Java and fully unit-tested, keeping parsing and
 * validation out of the Activity.
 */
public final class ConfigFormParser {
    private ConfigFormParser() {
    }

    /** Field keys intentionally match the persistent snapshot keys. */
    public static Map<String, String> toRawValues(AppConfig config) {
        Map<String, String> raw = new LinkedHashMap<String, String>();
        raw.put(ConfigCodec.KEY_TEMPERATURE_LOW, Double.toString(config.getTemperatureLowC()));
        raw.put(ConfigCodec.KEY_TEMPERATURE_HIGH, Double.toString(config.getTemperatureHighC()));
        raw.put(ConfigCodec.KEY_SYSTOLIC_GRADE1, Integer.toString(config.getSystolicGrade1MinMmHg()));
        raw.put(ConfigCodec.KEY_SYSTOLIC_GRADE2, Integer.toString(config.getSystolicGrade2MinMmHg()));
        raw.put(ConfigCodec.KEY_SYSTOLIC_GRADE3, Integer.toString(config.getSystolicGrade3MinMmHg()));
        raw.put(ConfigCodec.KEY_DIASTOLIC_GRADE1, Integer.toString(config.getDiastolicGrade1MinMmHg()));
        raw.put(ConfigCodec.KEY_DIASTOLIC_GRADE2, Integer.toString(config.getDiastolicGrade2MinMmHg()));
        raw.put(ConfigCodec.KEY_DIASTOLIC_GRADE3, Integer.toString(config.getDiastolicGrade3MinMmHg()));
        raw.put(ConfigCodec.KEY_PULSE_LOW, Integer.toString(config.getPulseLowBpm()));
        raw.put(ConfigCodec.KEY_PULSE_HIGH, Integer.toString(config.getPulseHighBpm()));
        raw.put(ConfigCodec.KEY_CONSECUTIVE_ABNORMAL, Integer.toString(config.getConsecutiveAbnormalCount()));
        raw.put(ConfigCodec.KEY_RETEST_INTERVAL, Integer.toString(config.getRetestIntervalMinutes()));
        return raw;
    }

    /**
     * Parses all fields and then applies the same validator used by
     * ConfigManager.saveConfig. On any error getConfig() is null and
     * getValidation() contains field-keyed messages for the UI.
     */
    public static ParseResult parse(Map<String, String> rawValues) {
        Map<String, String> raw = rawValues == null ? Collections.<String, String>emptyMap() : rawValues;
        List<ValidationResult.Issue> issues = new ArrayList<ValidationResult.Issue>();

        Double tempLow = readDouble(raw, ConfigCodec.KEY_TEMPERATURE_LOW, "体温低限", issues);
        Double tempHigh = readDouble(raw, ConfigCodec.KEY_TEMPERATURE_HIGH, "体温高限", issues);
        Integer s1 = readInt(raw, ConfigCodec.KEY_SYSTOLIC_GRADE1, "收缩压 1 级阈值", issues);
        Integer s2 = readInt(raw, ConfigCodec.KEY_SYSTOLIC_GRADE2, "收缩压 2 级阈值", issues);
        Integer s3 = readInt(raw, ConfigCodec.KEY_SYSTOLIC_GRADE3, "收缩压 3 级阈值", issues);
        Integer d1 = readInt(raw, ConfigCodec.KEY_DIASTOLIC_GRADE1, "舒张压 1 级阈值", issues);
        Integer d2 = readInt(raw, ConfigCodec.KEY_DIASTOLIC_GRADE2, "舒张压 2 级阈值", issues);
        Integer d3 = readInt(raw, ConfigCodec.KEY_DIASTOLIC_GRADE3, "舒张压 3 级阈值", issues);
        Integer pLow = readInt(raw, ConfigCodec.KEY_PULSE_LOW, "脉搏低限", issues);
        Integer pHigh = readInt(raw, ConfigCodec.KEY_PULSE_HIGH, "脉搏高限", issues);
        Integer count = readInt(raw, ConfigCodec.KEY_CONSECUTIVE_ABNORMAL, "连续异常触发次数", issues);
        Integer interval = readInt(raw, ConfigCodec.KEY_RETEST_INTERVAL, "复测间隔", issues);

        if (!issues.isEmpty()) {
            return new ParseResult(null, new ValidationResult(issues));
        }

        AppConfig candidate = AppConfig.builder()
                .temperatureLowC(tempLow)
                .temperatureHighC(tempHigh)
                .systolicGrade1MinMmHg(s1)
                .systolicGrade2MinMmHg(s2)
                .systolicGrade3MinMmHg(s3)
                .diastolicGrade1MinMmHg(d1)
                .diastolicGrade2MinMmHg(d2)
                .diastolicGrade3MinMmHg(d3)
                .pulseLowBpm(pLow)
                .pulseHighBpm(pHigh)
                .consecutiveAbnormalCount(count)
                .retestIntervalMinutes(interval)
                .build();
        ValidationResult validation = ConfigValidator.validate(candidate);
        if (!validation.isValid()) {
            return new ParseResult(null, validation);
        }
        return new ParseResult(candidate, validation);
    }

    private static Double readDouble(Map<String, String> raw, String key, String label,
                                    List<ValidationResult.Issue> issues) {
        String text = raw.get(key);
        if (text == null || text.trim().length() == 0) {
            issues.add(new ValidationResult.Issue(key, label + "不能为空"));
            return null;
        }
        try {
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException e) {
            issues.add(new ValidationResult.Issue(key, label + "请输入数字"));
            return null;
        }
    }

    private static Integer readInt(Map<String, String> raw, String key, String label,
                                   List<ValidationResult.Issue> issues) {
        String text = raw.get(key);
        if (text == null || text.trim().length() == 0) {
            issues.add(new ValidationResult.Issue(key, label + "不能为空"));
            return null;
        }
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            issues.add(new ValidationResult.Issue(key, label + "请输入整数"));
            return null;
        }
    }

    public static final class ParseResult {
        private final AppConfig config;
        private final ValidationResult validation;

        private ParseResult(AppConfig config, ValidationResult validation) {
            this.config = config;
            this.validation = validation;
        }

        public boolean isValid() { return config != null && validation.isValid(); }
        public AppConfig getConfig() { return config; }
        public ValidationResult getValidation() { return validation; }
    }
}

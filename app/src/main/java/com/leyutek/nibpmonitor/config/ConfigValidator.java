package com.leyutek.nibpmonitor.config;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java validation of the complete configuration snapshot.
 * No Android classes are used here, so every rule is covered by JVM unit tests.
 */
public final class ConfigValidator {
    public static final double TEMPERATURE_MIN_C = 30.0;
    public static final double TEMPERATURE_MAX_C = 45.0;
    public static final int SYSTOLIC_MIN_MMHG = 50;
    public static final int SYSTOLIC_MAX_MMHG = 300;
    public static final int DIASTOLIC_MIN_MMHG = 30;
    public static final int DIASTOLIC_MAX_MMHG = 200;
    public static final int PULSE_MIN_BPM = 20;
    public static final int PULSE_MAX_BPM = 250;
    public static final int CONSECUTIVE_ABNORMAL_MIN = 1;
    public static final int CONSECUTIVE_ABNORMAL_MAX = 20;
    public static final int RETEST_INTERVAL_MIN_MINUTES = 1;
    public static final int RETEST_INTERVAL_MAX_MINUTES = 1440;

    private ConfigValidator() {
    }

    public static ValidationResult validate(AppConfig config) {
        if (config == null) {
            List<ValidationResult.Issue> n = new ArrayList<ValidationResult.Issue>();
            n.add(new ValidationResult.Issue("config", "配置不能为空"));
            return new ValidationResult(n);
        }

        List<ValidationResult.Issue> issues = new ArrayList<ValidationResult.Issue>();

        double tempLow = config.getTemperatureLowC();
        double tempHigh = config.getTemperatureHighC();
        if (!finite(tempLow)) {
            issues.add(new ValidationResult.Issue("temperatureLowC", "体温低限必须是有限数值"));
        } else if (tempLow < TEMPERATURE_MIN_C || tempLow > TEMPERATURE_MAX_C) {
            issues.add(new ValidationResult.Issue("temperatureLowC",
                    "体温低限必须在 " + TEMPERATURE_MIN_C + " 到 " + TEMPERATURE_MAX_C + " °C 之间"));
        }
        if (!finite(tempHigh)) {
            issues.add(new ValidationResult.Issue("temperatureHighC", "体温高限必须是有限数值"));
        } else if (tempHigh < TEMPERATURE_MIN_C || tempHigh > TEMPERATURE_MAX_C) {
            issues.add(new ValidationResult.Issue("temperatureHighC",
                    "体温高限必须在 " + TEMPERATURE_MIN_C + " 到 " + TEMPERATURE_MAX_C + " °C 之间"));
        }
        if (finite(tempLow) && finite(tempHigh) && !(tempLow < tempHigh)) {
            String message = "体温低限必须小于体温高限";
            issues.add(new ValidationResult.Issue("temperatureLowC", message));
            issues.add(new ValidationResult.Issue("temperatureHighC", message));
        }

        int s1 = config.getSystolicGrade1MinMmHg();
        int s2 = config.getSystolicGrade2MinMmHg();
        int s3 = config.getSystolicGrade3MinMmHg();
        checkRange(issues, "systolicGrade1MinMmHg", s1, SYSTOLIC_MIN_MMHG, SYSTOLIC_MAX_MMHG);
        checkRange(issues, "systolicGrade2MinMmHg", s2, SYSTOLIC_MIN_MMHG, SYSTOLIC_MAX_MMHG);
        checkRange(issues, "systolicGrade3MinMmHg", s3, SYSTOLIC_MIN_MMHG, SYSTOLIC_MAX_MMHG);
        if (!(s1 < s2 && s2 < s3)) {
            String message = "收缩压分级阈值必须严格递增：一级 < 二级 < 三级";
            issues.add(new ValidationResult.Issue("systolicGrade1MinMmHg", message));
            issues.add(new ValidationResult.Issue("systolicGrade2MinMmHg", message));
            issues.add(new ValidationResult.Issue("systolicGrade3MinMmHg", message));
        }

        int d1 = config.getDiastolicGrade1MinMmHg();
        int d2 = config.getDiastolicGrade2MinMmHg();
        int d3 = config.getDiastolicGrade3MinMmHg();
        checkRange(issues, "diastolicGrade1MinMmHg", d1, DIASTOLIC_MIN_MMHG, DIASTOLIC_MAX_MMHG);
        checkRange(issues, "diastolicGrade2MinMmHg", d2, DIASTOLIC_MIN_MMHG, DIASTOLIC_MAX_MMHG);
        checkRange(issues, "diastolicGrade3MinMmHg", d3, DIASTOLIC_MIN_MMHG, DIASTOLIC_MAX_MMHG);
        if (!(d1 < d2 && d2 < d3)) {
            String message = "舒张压分级阈值必须严格递增：一级 < 二级 < 三级";
            issues.add(new ValidationResult.Issue("diastolicGrade1MinMmHg", message));
            issues.add(new ValidationResult.Issue("diastolicGrade2MinMmHg", message));
            issues.add(new ValidationResult.Issue("diastolicGrade3MinMmHg", message));
        }

        int pulseLow = config.getPulseLowBpm();
        int pulseHigh = config.getPulseHighBpm();
        checkRange(issues, "pulseLowBpm", pulseLow, PULSE_MIN_BPM, PULSE_MAX_BPM);
        checkRange(issues, "pulseHighBpm", pulseHigh, PULSE_MIN_BPM, PULSE_MAX_BPM);
        if (!(pulseLow < pulseHigh)) {
            String message = "脉搏低限必须小于脉搏高限";
            issues.add(new ValidationResult.Issue("pulseLowBpm", message));
            issues.add(new ValidationResult.Issue("pulseHighBpm", message));
        }

        checkRange(issues, "consecutiveAbnormalCount",
                config.getConsecutiveAbnormalCount(), CONSECUTIVE_ABNORMAL_MIN, CONSECUTIVE_ABNORMAL_MAX);
        checkRange(issues, "retestIntervalMinutes",
                config.getRetestIntervalMinutes(), RETEST_INTERVAL_MIN_MINUTES, RETEST_INTERVAL_MAX_MINUTES);

        return new ValidationResult(issues);
    }

    private static void checkRange(List<ValidationResult.Issue> issues, String field,
                                   int value, int min, int max) {
        if (value < min || value > max) {
            issues.add(new ValidationResult.Issue(field,
                    "必须在 " + min + " 到 " + max + " 之间，实际为 " + value));
        }
    }

    private static boolean finite(double value) {
        return !Double.isNaN(value) && !Double.isInfinite(value);
    }
}

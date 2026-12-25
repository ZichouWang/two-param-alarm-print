package com.leyutek.nibpmonitor.config;

/**
 * DEMO PROVISIONAL DEFAULTS - NOT CLINICAL GUIDANCE.
 *
 * <p>These values were proposed by member C so round 1 can run and be reviewed.
 * A/B and the product owner must confirm or replace them before they are used
 * for any clinical decision. This is assumption H3 in the demo explanation.
 */
public final class ConfigDefaults {
    public static final int SCHEMA_VERSION = 1;

    public static final double TEMPERATURE_LOW_C = 36.0;
    public static final double TEMPERATURE_HIGH_C = 37.3;

    public static final int SYSTOLIC_GRADE1_MIN_MMHG = 140;
    public static final int SYSTOLIC_GRADE2_MIN_MMHG = 160;
    public static final int SYSTOLIC_GRADE3_MIN_MMHG = 180;
    public static final int DIASTOLIC_GRADE1_MIN_MMHG = 90;
    public static final int DIASTOLIC_GRADE2_MIN_MMHG = 100;
    public static final int DIASTOLIC_GRADE3_MIN_MMHG = 110;

    public static final int PULSE_LOW_BPM = 60;
    public static final int PULSE_HIGH_BPM = 100;
    public static final int CONSECUTIVE_ABNORMAL_COUNT = 3;
    public static final int RETEST_INTERVAL_MINUTES = 15;

    private ConfigDefaults() {
    }

    /** Returns a fresh immutable default snapshot. */
    public static AppConfig create() {
        return new AppConfig.Builder().build();
    }
}

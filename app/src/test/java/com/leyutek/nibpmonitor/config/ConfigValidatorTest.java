package com.leyutek.nibpmonitor.config;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ConfigValidatorTest {
    private static ValidationResult validate(AppConfig c) {
        return ConfigValidator.validate(c);
    }

    @Test
    public void defaultConfigIsValid() {
        assertTrue(validate(ConfigDefaults.create()).isValid());
    }

    @Test
    public void nullConfigIsRejected() {
        ValidationResult r = validate(null);
        assertFalse(r.isValid());
        assertTrue(r.hasIssueOnField("config"));
    }

    @Test
    public void nonFiniteOrOutOfRangeTemperatureIsRejected() {
        assertFalse(validate(ConfigDefaults.create().toBuilder().temperatureLowC(Double.NaN).build()).isValid());
        ValidationResult infiniteHigh = validate(ConfigDefaults.create().toBuilder().temperatureHighC(Double.POSITIVE_INFINITY).build());
        assertFalse(infiniteHigh.isValid());
        assertTrue(infiniteHigh.hasIssueOnField("temperatureHighC"));
        assertFalse(validate(ConfigDefaults.create().toBuilder().temperatureLowC(29.9).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().temperatureHighC(45.1).build()).isValid());
        assertTrue(validate(ConfigDefaults.create().toBuilder().temperatureLowC(30.0).temperatureHighC(45.0).build()).isValid());
    }

    @Test
    public void temperatureLowMustBeBelowHigh() {
        ValidationResult r = validate(ConfigDefaults.create().toBuilder().temperatureLowC(37.3).build());
        assertTrue(r.hasIssueOnField("temperatureLowC"));
        assertTrue(r.hasIssueOnField("temperatureHighC"));
        assertFalse(r.isValid());
    }

    @Test
    public void systolicThresholdsMustBeStrictlyIncreasing() {
        AppConfig c = ConfigDefaults.create().toBuilder()
                .systolicGrade1MinMmHg(160)
                .systolicGrade2MinMmHg(160)
                .build();
        ValidationResult r = validate(c);
        assertTrue(r.hasIssueOnField("systolicGrade1MinMmHg"));
        assertFalse(r.isValid());
    }

    @Test
    public void diastolicThresholdsMustBeStrictlyIncreasing() {
        AppConfig c = ConfigDefaults.create().toBuilder()
                .diastolicGrade2MinMmHg(90)
                .build();
        ValidationResult r = validate(c);
        assertTrue(r.hasIssueOnField("diastolicGrade1MinMmHg"));
        assertFalse(r.isValid());
    }

    @Test
    public void pulseBandAndRangeAreValidated() {
        assertTrue(validate(ConfigDefaults.create().toBuilder().pulseLowBpm(100).build()).hasIssueOnField("pulseLowBpm"));
        assertFalse(validate(ConfigDefaults.create().toBuilder().pulseHighBpm(19).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().pulseHighBpm(251).build()).isValid());
        assertTrue(validate(ConfigDefaults.create().toBuilder().pulseLowBpm(20).pulseHighBpm(250).build()).isValid());
    }

    @Test
    public void ruleCountAndRetestIntervalBoundariesAreValidated() {
        assertFalse(validate(ConfigDefaults.create().toBuilder().consecutiveAbnormalCount(0).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().consecutiveAbnormalCount(21).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().retestIntervalMinutes(0).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().retestIntervalMinutes(1441).build()).isValid());
        assertTrue(validate(ConfigDefaults.create().toBuilder()
                .consecutiveAbnormalCount(20).retestIntervalMinutes(1440).build()).isValid());
    }

    @Test
    public void orderingProblemFlagsEveryInvolvedField() {
        ValidationResult sys = validate(ConfigDefaults.create().toBuilder().systolicGrade3MinMmHg(150).build());
        assertTrue(sys.hasIssueOnField("systolicGrade1MinMmHg"));
        assertTrue(sys.hasIssueOnField("systolicGrade2MinMmHg"));
        assertTrue(sys.hasIssueOnField("systolicGrade3MinMmHg"));

        ValidationResult dia = validate(ConfigDefaults.create().toBuilder().diastolicGrade3MinMmHg(85).build());
        assertTrue(dia.hasIssueOnField("diastolicGrade1MinMmHg"));
        assertTrue(dia.hasIssueOnField("diastolicGrade2MinMmHg"));
        assertTrue(dia.hasIssueOnField("diastolicGrade3MinMmHg"));

        ValidationResult pulse = validate(ConfigDefaults.create().toBuilder().pulseLowBpm(100).build());
        assertTrue(pulse.hasIssueOnField("pulseLowBpm"));
        assertTrue(pulse.hasIssueOnField("pulseHighBpm"));
    }

    @Test
    public void allRangeBoundariesAreAcceptedAndJustOutsideAreRejected() {
        AppConfig lowEdge = ConfigDefaults.create().toBuilder()
                .temperatureLowC(30.0).temperatureHighC(45.0)
                .systolicGrade1MinMmHg(50).systolicGrade2MinMmHg(51).systolicGrade3MinMmHg(52)
                .diastolicGrade1MinMmHg(30).diastolicGrade2MinMmHg(31).diastolicGrade3MinMmHg(32)
                .pulseLowBpm(20).pulseHighBpm(21)
                .consecutiveAbnormalCount(1).retestIntervalMinutes(1).build();
        assertTrue(validate(lowEdge).isValid());

        AppConfig highEdge = ConfigDefaults.create().toBuilder()
                .temperatureLowC(30.0).temperatureHighC(45.0)
                .systolicGrade1MinMmHg(50).systolicGrade2MinMmHg(150).systolicGrade3MinMmHg(300)
                .diastolicGrade1MinMmHg(30).diastolicGrade2MinMmHg(100).diastolicGrade3MinMmHg(200)
                .pulseLowBpm(249).pulseHighBpm(250)
                .consecutiveAbnormalCount(20).retestIntervalMinutes(1440).build();
        assertTrue(validate(highEdge).isValid());

        assertFalse(validate(ConfigDefaults.create().toBuilder().systolicGrade1MinMmHg(49).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().systolicGrade3MinMmHg(301).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().diastolicGrade1MinMmHg(29).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().diastolicGrade3MinMmHg(201).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().pulseLowBpm(19).build()).isValid());
        assertFalse(validate(ConfigDefaults.create().toBuilder().pulseHighBpm(251).build()).isValid());
    }

    @Test
    public void validatorCollectsMultipleIssuesAtOnce() {
        ValidationResult r = validate(ConfigDefaults.create().toBuilder()
                .temperatureHighC(20.0)
                .pulseLowBpm(120)
                .consecutiveAbnormalCount(0)
                .build());
        assertFalse(r.isValid());
        assertTrue(r.hasIssueOnField("temperatureHighC"));
        assertTrue(r.hasIssueOnField("pulseLowBpm"));
        assertTrue(r.hasIssueOnField("consecutiveAbnormalCount"));
        assertTrue(r.getIssues().size() >= 3);
    }
}
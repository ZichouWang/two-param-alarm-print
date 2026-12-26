package com.leyutek.nibpmonitor.config;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ConfigFormParserTest {
    @Test
    public void rawValuesRoundTripToSameConfig() {
        AppConfig source = ConfigDefaults.create().toBuilder()
                .temperatureHighC(37.5).retestIntervalMinutes(30).build();
        ConfigFormParser.ParseResult result = ConfigFormParser.parse(ConfigFormParser.toRawValues(source));

        assertTrue(result.isValid());
        assertEquals(source, result.getConfig());
    }

    @Test
    public void missingAndBlankFieldsAreFieldLevelErrors() {
        Map<String, String> raw = ConfigFormParser.toRawValues(ConfigDefaults.create());
        raw.put(ConfigCodec.KEY_TEMPERATURE_LOW, "");
        raw.put(ConfigCodec.KEY_PULSE_HIGH, "   ");

        ConfigFormParser.ParseResult result = ConfigFormParser.parse(raw);

        assertFalse(result.isValid());
        assertNull(result.getConfig());
        assertTrue(result.getValidation().hasIssueOnField(ConfigCodec.KEY_TEMPERATURE_LOW));
        assertTrue(result.getValidation().hasIssueOnField(ConfigCodec.KEY_PULSE_HIGH));
    }

    @Test
    public void nonNumericTextIsRejected() {
        Map<String, String> raw = ConfigFormParser.toRawValues(ConfigDefaults.create());
        raw.put(ConfigCodec.KEY_TEMPERATURE_HIGH, "hot");
        raw.put(ConfigCodec.KEY_CONSECUTIVE_ABNORMAL, "three");

        ConfigFormParser.ParseResult result = ConfigFormParser.parse(raw);

        assertFalse(result.isValid());
        assertTrue(result.getValidation().hasIssueOnField(ConfigCodec.KEY_TEMPERATURE_HIGH));
        assertTrue(result.getValidation().hasIssueOnField(ConfigCodec.KEY_CONSECUTIVE_ABNORMAL));
    }

    @Test
    public void invalidCrossFieldValuesUseTheSameValidatorAsSave() {
        Map<String, String> raw = ConfigFormParser.toRawValues(ConfigDefaults.create());
        raw.put(ConfigCodec.KEY_TEMPERATURE_LOW, "37.5");

        ConfigFormParser.ParseResult result = ConfigFormParser.parse(raw);

        assertFalse(result.isValid());
        assertNull(result.getConfig());
        assertTrue(result.getValidation().hasIssueOnField(ConfigCodec.KEY_TEMPERATURE_LOW));
        assertTrue(result.getValidation().hasIssueOnField(ConfigCodec.KEY_TEMPERATURE_HIGH));
    }

    @Test
    public void leadingAndTrailingSpacesAroundNumbersAreAccepted() {
        Map<String, String> raw = ConfigFormParser.toRawValues(ConfigDefaults.create());
        raw.put(ConfigCodec.KEY_PULSE_LOW, " 55 ");
        raw.put(ConfigCodec.KEY_RETEST_INTERVAL, " 30 ");

        ConfigFormParser.ParseResult result = ConfigFormParser.parse(raw);

        assertTrue(result.isValid());
        assertEquals(55, result.getConfig().getPulseLowBpm());
        assertEquals(30, result.getConfig().getRetestIntervalMinutes());
    }

    @Test
    public void nullMapDoesNotCrashAndReturnsFieldErrors() {
        ConfigFormParser.ParseResult result = ConfigFormParser.parse(null);
        assertFalse(result.isValid());
        assertEquals(12, result.getValidation().getIssues().size());
    }
}

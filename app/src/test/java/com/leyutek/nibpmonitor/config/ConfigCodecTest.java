package com.leyutek.nibpmonitor.config;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class ConfigCodecTest {
    @Test
    public void roundTripRestoresEveryField() throws Exception {
        AppConfig original = ConfigDefaults.create().toBuilder()
                .temperatureLowC(35.8)
                .temperatureHighC(37.8)
                .systolicGrade1MinMmHg(135)
                .systolicGrade2MinMmHg(155)
                .systolicGrade3MinMmHg(175)
                .diastolicGrade1MinMmHg(85)
                .diastolicGrade2MinMmHg(95)
                .diastolicGrade3MinMmHg(105)
                .pulseLowBpm(55)
                .pulseHighBpm(110)
                .consecutiveAbnormalCount(4)
                .retestIntervalMinutes(30)
                .build();

        String encoded = ConfigCodec.encode(original);
        AppConfig decoded = ConfigCodec.decode(encoded);

        assertEquals(original, decoded);
        assertTrue(encoded.contains("schemaVersion=1"));
        assertTrue(encoded.contains("temperatureHighC=37.8"));
    }

    @Test
    public void missingKnownFieldFallsBackToDefault() throws Exception {
        String encoded = ConfigCodec.encode(ConfigDefaults.create());
        String withoutHigh = encoded.replace("temperatureHighC=37.3\n", "");

        AppConfig decoded = ConfigCodec.decode(withoutHigh);

        assertEquals(ConfigDefaults.TEMPERATURE_HIGH_C, decoded.getTemperatureHighC(), 0.0);
        assertTrue(ConfigValidator.validate(decoded).isValid());
    }

    @Test
    public void missingKnownFieldIsListedByMissingFieldKeys() throws Exception {
        String withoutHigh = ConfigCodec.encode(ConfigDefaults.create())
                .replace("temperatureHighC=37.3\n", "");

        assertEquals(java.util.Collections.singletonList("temperatureHighC"),
                ConfigCodec.missingFieldKeys(withoutHigh));
        assertTrue(ConfigCodec.missingFieldKeys(ConfigCodec.encode(ConfigDefaults.create())).isEmpty());
    }

    @Test
    public void unknownFieldIsIgnored() throws Exception {
        String encoded = ConfigCodec.encode(ConfigDefaults.create()) + "futureField=abc\n";

        assertEquals(ConfigDefaults.create(), ConfigCodec.decode(encoded));
    }

    @Test
    public void malformedNumberFailsWithFormatException() {
        String encoded = ConfigCodec.encode(ConfigDefaults.create())
                .replace("temperatureHighC=37.3", "temperatureHighC=not-a-number");
        expectFormatException(encoded);
    }

    @Test
    public void missingSchemaVersionFails() {
        String encoded = ConfigCodec.encode(ConfigDefaults.create()).replace("schemaVersion=1\n", "");
        expectFormatException(encoded);
    }

    @Test
    public void unsupportedSchemaVersionFails() {
        String encoded = ConfigCodec.encode(ConfigDefaults.create()).replace("schemaVersion=1", "schemaVersion=999");
        expectFormatException(encoded);
    }

    @Test
    public void invalidCrossFieldSnapshotFails() {
        String encoded = ConfigCodec.encode(ConfigDefaults.create())
                .replace("temperatureHighC=37.3", "temperatureHighC=35.0");
        expectFormatException(encoded);
    }

    @Test
    public void lineWithoutEqualsFails() {
        expectFormatException("schemaVersion=1\nthis is not a pair\n");
    }

    @Test
    public void decodeRejectsNullOrEmptyText() {
        expectFormatException(null);
        expectFormatException("");
    }

    private static void expectFormatException(String text) {
        try {
            ConfigCodec.decode(text);
            fail("Expected FormatException");
        } catch (ConfigCodec.FormatException expected) {
            assertFalse(expected.getMessage().isEmpty());
        }
    }
}

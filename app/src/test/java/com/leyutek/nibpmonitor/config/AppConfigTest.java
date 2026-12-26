package com.leyutek.nibpmonitor.config;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class AppConfigTest {
    @Test
    public void defaultsArePresentAndValid() {
        AppConfig defaults = ConfigDefaults.create();
        assertEquals(36.0, defaults.getTemperatureLowC(), 0.0);
        assertEquals(37.3, defaults.getTemperatureHighC(), 0.0);
        assertEquals(140, defaults.getSystolicGrade1MinMmHg());
        assertEquals(160, defaults.getSystolicGrade2MinMmHg());
        assertEquals(180, defaults.getSystolicGrade3MinMmHg());
        assertEquals(90, defaults.getDiastolicGrade1MinMmHg());
        assertEquals(100, defaults.getDiastolicGrade2MinMmHg());
        assertEquals(110, defaults.getDiastolicGrade3MinMmHg());
        assertEquals(60, defaults.getPulseLowBpm());
        assertEquals(100, defaults.getPulseHighBpm());
        assertEquals(3, defaults.getConsecutiveAbnormalCount());
        assertEquals(15, defaults.getRetestIntervalMinutes());
        assertTrue(ConfigValidator.validate(defaults).isValid());
    }

    @Test
    public void toBuilderChangesCopyOnly() {
        AppConfig original = ConfigDefaults.create();
        AppConfig changed = original.toBuilder().temperatureHighC(37.5).build();

        assertEquals(37.3, original.getTemperatureHighC(), 0.0);
        assertEquals(37.5, changed.getTemperatureHighC(), 0.0);
        assertNotEquals(original, changed);
        assertFalse(changed.equals(original));
    }

    @Test
    public void builtSnapshotDoesNotFollowLaterBuilderMutations() {
        AppConfig.Builder builder = ConfigDefaults.create().toBuilder();
        AppConfig snapshot = builder.temperatureHighC(37.5).build();
        builder.temperatureHighC(40.0);

        assertEquals(37.5, snapshot.getTemperatureHighC(), 0.0);
    }

    @Test
    public void equalsAndHashCodeUseAllValues() {
        AppConfig a = ConfigDefaults.create();
        AppConfig b = new AppConfig.Builder(ConfigDefaults.create()).build();
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());

        AppConfig changed = a.toBuilder().retestIntervalMinutes(20).build();
        assertNotEquals(a, changed);
    }
}

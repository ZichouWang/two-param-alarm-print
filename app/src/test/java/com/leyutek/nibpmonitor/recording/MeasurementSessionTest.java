package com.leyutek.nibpmonitor.recording;

import com.leyutek.nibpmonitor.data.Measurement;
import com.leyutek.nibpmonitor.data.WaveformSample;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MeasurementSessionTest {
    @Test
    public void collectsIndependentChannelsWithOffsetsAndSnapshotFields() {
        MeasurementSession session = new MeasurementSession();
        session.start(1_000L, 5_000L);
        assertTrue(session.isActive());

        session.recordCuff(5_500L, 12);
        session.recordTemperatures(6_250L, 36.6f, true, 36.5f, true);
        session.recordCuff(6_000L, 28);
        session.recordTemperatures(7_250L, 38.0f, false, 37.0f, true);
        session.recordCuff(8_000L, 0);

        MeasurementSnapshot snapshot = MeasurementSnapshot.capture(
                120, 80, 93, 72);
        MeasurementSession.Result result = session.finish(9_999L, snapshot);
        assertNotNull(result);
        assertFalse(session.isActive());

        Measurement m = result.getMeasurement();
        assertEquals(0L, m.getId());
        assertEquals(9_999L, m.getMeasuredAt());
        assertEquals(9_999L, m.getCreatedAt());
        assertEquals(38.0f, m.getTemp1(), 0.001f);
        assertEquals(37.0f, m.getTemp2(), 0.001f);
        assertFalse(m.isTemp1Lead());
        assertTrue(m.isTemp2Lead());
        assertEquals(120, m.getSys());
        assertEquals(80, m.getDia());
        assertEquals(93, m.getMap());
        assertEquals(72, m.getPulseRate());
        assertTrue(m.hasNibp());
        assertNull(m.getPatientId());

        List<WaveformSample> waves = result.getWaveforms();
        assertEquals(6, waves.size());
        assertSample(waves.get(0), WaveformSample.CHANNEL_CUFF, 0, 500L, 12.0);
        assertSample(waves.get(1), WaveformSample.CHANNEL_TEMP1, 0, 1_250L, 36.6);
        assertSample(waves.get(2), WaveformSample.CHANNEL_TEMP2, 0, 1_250L, 36.5);
        assertSample(waves.get(3), WaveformSample.CHANNEL_CUFF, 1, 1_000L, 28.0);
        assertSample(waves.get(4), WaveformSample.CHANNEL_TEMP2, 1, 2_250L, 37.0);
        assertSample(waves.get(5), WaveformSample.CHANNEL_CUFF, 2, 3_000L, 0.0);
    }

    @Test
    public void finishedSessionIsNotWrittenTwiceAndFurtherSamplesAreIgnored() {
        MeasurementSession session = new MeasurementSession();
        session.start(1_000L, 1_000L);
        session.recordCuff(1_200L, 10);
        MeasurementSnapshot snapshot = MeasurementSnapshot.capture(
                120, 80, 93, 70);
        MeasurementSession.Result first = session.finish(2_000L, snapshot);
        assertNotNull(first);
        session.recordCuff(2_100L, 99);
        assertNull(session.finish(2_200L, snapshot));
        assertEquals(1, first.getWaveforms().size());
        assertEquals(10.0, first.getWaveforms().get(0).getValue(), 0.001);
    }

    @Test
    public void cancelDiscardsDataAndClampsNegativeOffsetToZero() {
        MeasurementSession session = new MeasurementSession();
        session.start(1_000L, 5_000L);
        session.recordCuff(4_500L, 7);
        MeasurementSession.Result result = session.finish(6_000L,
                MeasurementSnapshot.capture(120, 80, 93, 70));
        assertNotNull(result);
        assertEquals(0L, result.getWaveforms().get(0).getOffsetMs());

        session.start(7_000L, 8_000L);
        session.recordCuff(8_500L, 5);
        session.cancel();
        assertFalse(session.isActive());
        assertNull(session.finish(9_000L, MeasurementSnapshot.capture(120, 80, 93, 70)));
    }

    @Test
    public void invalidNibpResultIsStillCapturedButMarkedInvalid() {
        MeasurementSnapshot snapshot = MeasurementSnapshot.capture(
                80, 120, 0, 0);
        assertFalse(snapshot.hasNibp());
        MeasurementSession session = new MeasurementSession();
        session.start(1L, 1L);
        MeasurementSession.Result result = session.finish(2L, snapshot);
        assertNotNull(result);
        assertFalse(result.getMeasurement().hasNibp());
        assertTrue(MeasurementSnapshot.isValidNibpResult(120, 80, 93, 70));
        assertFalse(MeasurementSnapshot.isValidNibpResult(120, 120, 93, 70));
    }

    @Test
    public void finishUsesLatestSessionTemperaturesWhenLiveDisplayFlagWasNeverOn() {
        // Regression for "measure NIBP without tapping start monitoring":
        // the Activity only records temperatures while the session is active,
        // not into its live-display fields. Completion passes NIBP values only.
        MeasurementSession session = new MeasurementSession();
        session.start(10_000L, 20_000L);
        session.recordTemperatures(21_000L, 36.8f, true, 37.1f, true);
        session.recordTemperatures(22_000L, 37.2f, true, 36.9f, false);
        MeasurementSession.Result result = session.finish(25_000L,
                MeasurementSnapshot.capture(118, 76, 90, 66));
        assertNotNull(result);
        Measurement m = result.getMeasurement();
        assertEquals(37.2f, m.getTemp1(), 0.001f);
        assertEquals(36.9f, m.getTemp2(), 0.001f);
        assertTrue(m.isTemp1Lead());
        assertFalse(m.isTemp2Lead());
        assertEquals(36.8f, result.getWaveforms().get(0).getValue(), 0.001);
    }

    @Test
    public void finishWithoutTemperatureSamplesKeepsSafeZeroDefaults() {
        MeasurementSession session = new MeasurementSession();
        session.start(10_000L, 20_000L);
        MeasurementSession.Result result = session.finish(25_000L,
                MeasurementSnapshot.capture(118, 76, 90, 66));
        assertNotNull(result);
        assertEquals(0f, result.getMeasurement().getTemp1(), 0.001f);
        assertEquals(0f, result.getMeasurement().getTemp2(), 0.001f);
        assertFalse(result.getMeasurement().isTemp1Lead());
        assertFalse(result.getMeasurement().isTemp2Lead());
        assertTrue(result.getWaveforms().isEmpty());
    }

    private static void assertSample(WaveformSample sample, String channel, int index,
                                     long offset, double value) {
        assertEquals(channel, sample.getChannel());
        assertEquals(index, sample.getSampleIndex());
        assertEquals(offset, sample.getOffsetMs());
        assertEquals(value, sample.getValue(), 0.0001);
        assertEquals(0L, sample.getMeasurementId());
    }
}

package com.leyutek.nibpmonitor.recording;

import com.leyutek.nibpmonitor.data.Measurement;
import com.leyutek.nibpmonitor.data.WaveformSample;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Thread-safe, Android-free collector for one NIBP measurement session.
 *
 * <p>The 500 ms cuff poller and the 1 s temperature poller run on different
 * scheduler threads, so recording methods are synchronized. Sample indexes are
 * independent per channel; offsets are clamped to be non-negative. A
 * temperature channel is recorded only while its lead is on and its value is
 * in a plausible finite range, avoiding a flat zero curve for a detached lead.
 */
public final class MeasurementSession {
    private boolean active;
    private long startElapsedMs;
    private final List<WaveformSample> waveforms = new ArrayList<WaveformSample>();
    private int nextCuffIndex;
    private int nextTemp1Index;
    private int nextTemp2Index;

    public synchronized void start(long wallTimeMs, long elapsedRealtimeMs) {
        clear();
        active = true;
        startElapsedMs = elapsedRealtimeMs;
    }

    public synchronized boolean isActive() {
        return active;
    }

    public synchronized void recordCuff(long elapsedRealtimeMs, int cuffPressure) {
        if (!active) return;
        long offset = offsetMs(elapsedRealtimeMs);
        waveforms.add(WaveformSample.builder()
                .measurementId(0L)
                .channel(WaveformSample.CHANNEL_CUFF)
                .sampleIndex(nextCuffIndex++)
                .offsetMs(offset)
                .value(cuffPressure)
                .build());
    }

    public synchronized void recordTemperatures(long elapsedRealtimeMs,
                                                float temp1, boolean temp1Lead,
                                                float temp2, boolean temp2Lead) {
        if (!active) return;
        long offset = offsetMs(elapsedRealtimeMs);
        if (temp1Lead && isRecordableTemperature(temp1)) {
            waveforms.add(WaveformSample.builder()
                    .measurementId(0L)
                    .channel(WaveformSample.CHANNEL_TEMP1)
                    .sampleIndex(nextTemp1Index++)
                    .offsetMs(offset)
                    .value(temp1)
                    .build());
        }
        if (temp2Lead && isRecordableTemperature(temp2)) {
            waveforms.add(WaveformSample.builder()
                    .measurementId(0L)
                    .channel(WaveformSample.CHANNEL_TEMP2)
                    .sampleIndex(nextTemp2Index++)
                    .offsetMs(offset)
                    .value(temp2)
                    .build());
        }
    }

    /**
     * Completes the active session and returns an immutable copy. Returns null
     * for a duplicate completion after the session was already finished or
     * cancelled, so a repeated end-status poll cannot insert twice.
     */
    public synchronized Result finish(long completedAtWallMs, MeasurementSnapshot snapshot) {
        if (!active || snapshot == null) return null;
        Measurement measurement = Measurement.builder()
                .patientId(null)
                .measuredAt(completedAtWallMs)
                .temp1(snapshot.getTemp1())
                .temp2(snapshot.getTemp2())
                .temp1Lead(snapshot.isTemp1Lead())
                .temp2Lead(snapshot.isTemp2Lead())
                .sys(snapshot.getSys())
                .dia(snapshot.getDia())
                .map(snapshot.getMap())
                .pulseRate(snapshot.getPulseRate())
                .hasNibp(snapshot.hasNibp())
                .createdAt(completedAtWallMs)
                .build();
        List<WaveformSample> copy =
                Collections.unmodifiableList(new ArrayList<WaveformSample>(waveforms));
        Result result = new Result(measurement, copy);
        clear();
        return result;
    }

    public synchronized void cancel() {
        clear();
    }

    private long offsetMs(long elapsedRealtimeMs) {
        return Math.max(0L, elapsedRealtimeMs - startElapsedMs);
    }

    private void clear() {
        active = false;
        startElapsedMs = 0L;
        waveforms.clear();
        nextCuffIndex = 0;
        nextTemp1Index = 0;
        nextTemp2Index = 0;
    }

    private static boolean isRecordableTemperature(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value) && value > 0f && value < 500f;
    }

    /** Completed, immutable session data. */
    public static final class Result {
        private final Measurement measurement;
        private final List<WaveformSample> waveforms;

        private Result(Measurement measurement, List<WaveformSample> waveforms) {
            this.measurement = measurement;
            this.waveforms = waveforms;
        }

        public Measurement getMeasurement() { return measurement; }
        public List<WaveformSample> getWaveforms() { return waveforms; }
    }
}

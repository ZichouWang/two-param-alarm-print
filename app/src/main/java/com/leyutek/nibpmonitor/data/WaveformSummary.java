package com.leyutek.nibpmonitor.data;

/** Per-measurement waveform counts used as the report's waveform digest. */
public final class WaveformSummary {
    private final long measurementId;
    private final int cuffCount;
    private final int temp1Count;
    private final int temp2Count;
    private final long durationMs;

    public WaveformSummary(long measurementId, int cuffCount, int temp1Count,
                           int temp2Count, long durationMs) {
        this.measurementId = measurementId;
        this.cuffCount = cuffCount;
        this.temp1Count = temp1Count;
        this.temp2Count = temp2Count;
        this.durationMs = Math.max(0L, durationMs);
    }

    public long getMeasurementId() { return measurementId; }
    public int getCuffCount() { return cuffCount; }
    public int getTemp1Count() { return temp1Count; }
    public int getTemp2Count() { return temp2Count; }
    public long getDurationMs() { return durationMs; }
    public int getTotalCount() { return cuffCount + temp1Count + temp2Count; }
}

package com.leyutek.nibpmonitor.report;

import com.leyutek.nibpmonitor.data.WaveformSummary;

import java.util.List;

/** Aggregate waveform-sample digest shown in a single-day report. */
public final class WaveformDaySummary {
    private final int cuffCount;
    private final int temp1Count;
    private final int temp2Count;
    private final int measurementsWithWaveform;
    private final long longestDurationMs;

    private WaveformDaySummary(int cuffCount, int temp1Count, int temp2Count,
                               int measurementsWithWaveform, long longestDurationMs) {
        this.cuffCount = cuffCount;
        this.temp1Count = temp1Count;
        this.temp2Count = temp2Count;
        this.measurementsWithWaveform = measurementsWithWaveform;
        this.longestDurationMs = longestDurationMs;
    }

    public static WaveformDaySummary from(List<WaveformSummary> summaries) {
        int cuff = 0;
        int temp1 = 0;
        int temp2 = 0;
        int withWaveform = 0;
        long longest = 0L;
        if (summaries != null) {
            for (WaveformSummary summary : summaries) {
                cuff += summary.getCuffCount();
                temp1 += summary.getTemp1Count();
                temp2 += summary.getTemp2Count();
                if (summary.getTotalCount() > 0) withWaveform++;
                longest = Math.max(longest, summary.getDurationMs());
            }
        }
        return new WaveformDaySummary(cuff, temp1, temp2, withWaveform, longest);
    }

    public int getCuffCount() { return cuffCount; }
    public int getTemp1Count() { return temp1Count; }
    public int getTemp2Count() { return temp2Count; }
    public int getTotalCount() { return cuffCount + temp1Count + temp2Count; }
    public int getMeasurementsWithWaveform() { return measurementsWithWaveform; }
    public long getLongestDurationMs() { return longestDurationMs; }
}

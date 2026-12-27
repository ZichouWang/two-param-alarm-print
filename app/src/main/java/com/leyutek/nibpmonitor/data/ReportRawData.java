package com.leyutek.nibpmonitor.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Raw database snapshot for one report day. Pure data; no Android imports. */
public final class ReportRawData {
    private final long dayStartMillis;
    private final List<Measurement> measurements;
    private final List<AlarmRecord> alarms;
    private final List<WaveformSummary> waveformSummaries;

    public ReportRawData(long dayStartMillis, List<Measurement> measurements,
                         List<AlarmRecord> alarms, List<WaveformSummary> waveformSummaries) {
        this.dayStartMillis = dayStartMillis;
        this.measurements = Collections.unmodifiableList(new ArrayList<Measurement>(measurements));
        this.alarms = Collections.unmodifiableList(new ArrayList<AlarmRecord>(alarms));
        this.waveformSummaries = Collections.unmodifiableList(new ArrayList<WaveformSummary>(waveformSummaries));
    }

    public long getDayStartMillis() { return dayStartMillis; }
    public List<Measurement> getMeasurements() { return measurements; }
    public List<AlarmRecord> getAlarms() { return alarms; }
    public List<WaveformSummary> getWaveformSummaries() { return waveformSummaries; }
}

package com.leyutek.nibpmonitor.report;

import com.leyutek.nibpmonitor.config.AppConfig;
import com.leyutek.nibpmonitor.data.AlarmRecord;
import com.leyutek.nibpmonitor.data.Measurement;
import com.leyutek.nibpmonitor.data.WaveformSummary;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure input to DailyReportAssembler: the selected date, the DB rows returned
 * by HealthRepository, the ConfigManager snapshot and the generation time.
 */
public final class DailyReportInput {
    private final long dayStartMillis;
    private final List<Measurement> measurements;
    private final List<AlarmRecord> alarms;
    private final List<WaveformSummary> waveformSummaries;
    private final AppConfig configSnapshot;
    private final long generatedAtMillis;

    public DailyReportInput(long dayStartMillis, List<Measurement> measurements,
                            List<AlarmRecord> alarms, List<WaveformSummary> waveformSummaries,
                            AppConfig configSnapshot, long generatedAtMillis) {
        this.dayStartMillis = dayStartMillis;
        this.measurements = Collections.unmodifiableList(
                new ArrayList<Measurement>(measurements));
        this.alarms = Collections.unmodifiableList(new ArrayList<AlarmRecord>(alarms));
        this.waveformSummaries = Collections.unmodifiableList(
                new ArrayList<WaveformSummary>(waveformSummaries));
        this.configSnapshot = configSnapshot;
        this.generatedAtMillis = generatedAtMillis;
    }

    public long getDayStartMillis() { return dayStartMillis; }
    public List<Measurement> getMeasurements() { return measurements; }
    public List<AlarmRecord> getAlarms() { return alarms; }
    public List<WaveformSummary> getWaveformSummaries() { return waveformSummaries; }
    public AppConfig getConfigSnapshot() { return configSnapshot; }
    public long getGeneratedAtMillis() { return generatedAtMillis; }
}

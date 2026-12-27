package com.leyutek.nibpmonitor.report;

import com.leyutek.nibpmonitor.config.AppConfig;
import com.leyutek.nibpmonitor.data.AlarmRecord;
import com.leyutek.nibpmonitor.data.Measurement;
import com.leyutek.nibpmonitor.data.WaveformSummary;
import com.leyutek.nibpmonitor.util.DateRanges;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Immutable, fully assembled single-day report model consumed by PDF rendering. */
public final class ReportData {
    public static final String DISCLAIMER = "本报告仅供健康管理参考，不作为临床诊断依据";

    private final long dayStartMillis;
    private final String patientIdLabel;
    private final long generatedAtMillis;
    private final AppConfig thresholds;
    private final HealthStats stats;
    private final HealthAssessment assessment;
    private final List<Measurement> measurements;
    private final List<AlarmRecord> alarms;
    private final List<WaveformSummary> waveformSummaries;
    private final WaveformDaySummary waveformDaySummary;

    public ReportData(long dayStartMillis, String patientIdLabel, long generatedAtMillis,
                      AppConfig thresholds, HealthStats stats, HealthAssessment assessment,
                      List<Measurement> measurements, List<AlarmRecord> alarms,
                      List<WaveformSummary> waveformSummaries,
                      WaveformDaySummary waveformDaySummary) {
        this.dayStartMillis = dayStartMillis;
        this.patientIdLabel = patientIdLabel == null ? "未登记" : patientIdLabel;
        this.generatedAtMillis = generatedAtMillis;
        this.thresholds = thresholds;
        this.stats = stats;
        this.assessment = assessment;
        this.measurements = Collections.unmodifiableList(
                new ArrayList<Measurement>(measurements));
        this.alarms = Collections.unmodifiableList(new ArrayList<AlarmRecord>(alarms));
        this.waveformSummaries = Collections.unmodifiableList(
                new ArrayList<WaveformSummary>(waveformSummaries));
        this.waveformDaySummary = waveformDaySummary;
    }

    public long getDayStartMillis() { return dayStartMillis; }
    public String getReportDate() { return DateRanges.formatDay(dayStartMillis); }
    public String getPatientIdLabel() { return patientIdLabel; }
    public long getGeneratedAtMillis() { return generatedAtMillis; }
    public AppConfig getThresholds() { return thresholds; }
    public HealthStats getStats() { return stats; }
    public HealthAssessment getAssessment() { return assessment; }
    public List<Measurement> getMeasurements() { return measurements; }
    public List<AlarmRecord> getAlarms() { return alarms; }
    public List<WaveformSummary> getWaveformSummaries() { return waveformSummaries; }
    public WaveformDaySummary getWaveformDaySummary() { return waveformDaySummary; }
    public String getDisclaimer() { return DISCLAIMER; }
}

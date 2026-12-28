package com.leyutek.nibpmonitor.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Data for the detail screen; {@link #getMeasurement()} is null when not found. */
public final class RecordDetailData {
    private final Measurement measurement;
    private final List<AlarmRecord> alarms;
    private final List<WaveformSample> waveforms;

    public RecordDetailData(Measurement measurement, List<AlarmRecord> alarms,
                            List<WaveformSample> waveforms) {
        this.measurement = measurement;
        this.alarms = Collections.unmodifiableList(new ArrayList<AlarmRecord>(alarms));
        this.waveforms = Collections.unmodifiableList(new ArrayList<WaveformSample>(waveforms));
    }

    public Measurement getMeasurement() { return measurement; }
    public List<AlarmRecord> getAlarms() { return alarms; }
    public List<WaveformSample> getWaveforms() { return waveforms; }
}

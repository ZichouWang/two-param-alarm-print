package com.leyutek.nibpmonitor.data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Measurement and alarm rows needed by the history list for one day. */
public final class DayReviewData {
    private final List<Measurement> measurements;
    private final List<AlarmRecord> alarms;

    public DayReviewData(List<Measurement> measurements, List<AlarmRecord> alarms) {
        this.measurements = Collections.unmodifiableList(new ArrayList<Measurement>(measurements));
        this.alarms = Collections.unmodifiableList(new ArrayList<AlarmRecord>(alarms));
    }

    public List<Measurement> getMeasurements() { return measurements; }
    public List<AlarmRecord> getAlarms() { return alarms; }
}

package com.leyutek.nibpmonitor.recording;

/**
 * Immutable snapshot of the values that finished a blood-pressure session.
 * Keeping the snapshot separate from the Session collector makes completion
 * deterministic even if polling fields change immediately afterwards.
 */
public final class MeasurementSnapshot {
    private final float temp1;
    private final float temp2;
    private final boolean temp1Lead;
    private final boolean temp2Lead;
    private final int sys;
    private final int dia;
    private final int map;
    private final int pulseRate;
    private final boolean hasNibp;

    private MeasurementSnapshot(float temp1, float temp2, boolean temp1Lead, boolean temp2Lead,
                                int sys, int dia, int map, int pulseRate, boolean hasNibp) {
        this.temp1 = temp1;
        this.temp2 = temp2;
        this.temp1Lead = temp1Lead;
        this.temp2Lead = temp2Lead;
        this.sys = sys;
        this.dia = dia;
        this.map = map;
        this.pulseRate = pulseRate;
        this.hasNibp = hasNibp;
    }

    /**
     * Captures a completed session. A result with zero/inconsistent values is
     * still stored as a measurement, but {@code hasNibp} is false so it cannot
     * influence blood-pressure statistics or alarms.
     */
    public static MeasurementSnapshot capture(float temp1, float temp2,
                                              boolean temp1Lead, boolean temp2Lead,
                                              int sys, int dia, int map, int pulseRate) {
        return new MeasurementSnapshot(temp1, temp2, temp1Lead, temp2Lead,
                sys, dia, map, pulseRate, isValidNibpResult(sys, dia, map, pulseRate));
    }

    public static boolean isValidNibpResult(int sys, int dia, int map, int pulseRate) {
        return sys > 0 && dia > 0 && sys > dia && map > 0 && pulseRate > 0;
    }

    public float getTemp1() { return temp1; }
    public float getTemp2() { return temp2; }
    public boolean isTemp1Lead() { return temp1Lead; }
    public boolean isTemp2Lead() { return temp2Lead; }
    public int getSys() { return sys; }
    public int getDia() { return dia; }
    public int getMap() { return map; }
    public int getPulseRate() { return pulseRate; }
    public boolean hasNibp() { return hasNibp; }
}

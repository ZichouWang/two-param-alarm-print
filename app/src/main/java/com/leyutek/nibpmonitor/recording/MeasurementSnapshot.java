package com.leyutek.nibpmonitor.recording;

/**
 * Immutable snapshot of the completed NIBP values of a session.
 *
 * <p>Temperature values are intentionally not passed in from the Activity:
 * they are owned by {@link MeasurementSession} and updated by
 * {@code recordTemperatures(...)} for the whole active recording window. This
 * keeps the saved temperature/lead fields correct even when the live-display
 * "start monitoring" flag is off and its UI fields were never updated.
 */
public final class MeasurementSnapshot {
    private final int sys;
    private final int dia;
    private final int map;
    private final int pulseRate;
    private final boolean hasNibp;

    private MeasurementSnapshot(int sys, int dia, int map, int pulseRate, boolean hasNibp) {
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
    public static MeasurementSnapshot capture(int sys, int dia, int map, int pulseRate) {
        return new MeasurementSnapshot(sys, dia, map, pulseRate,
                isValidNibpResult(sys, dia, map, pulseRate));
    }

    public static boolean isValidNibpResult(int sys, int dia, int map, int pulseRate) {
        return sys > 0 && dia > 0 && sys > dia && map > 0 && pulseRate > 0;
    }

    public int getSys() { return sys; }
    public int getDia() { return dia; }
    public int getMap() { return map; }
    public int getPulseRate() { return pulseRate; }
    public boolean hasNibp() { return hasNibp; }
}

package com.leyutek.nibpmonitor.config;

/**
 * Immutable snapshot of the single-device demo's thresholds and alert rules.
 *
 * <p>This class is only data. It does not decide whether a measurement is
 * abnormal; that classification remains the responsibility of module A.
 * Use {@link #toBuilder()} to derive a changed copy and pass the candidate
 * to {@link ConfigManager#saveConfig(AppConfig)} so validation is enforced.
 */
public final class AppConfig {
    private final double temperatureLowC;
    private final double temperatureHighC;
    private final int systolicGrade1MinMmHg;
    private final int systolicGrade2MinMmHg;
    private final int systolicGrade3MinMmHg;
    private final int diastolicGrade1MinMmHg;
    private final int diastolicGrade2MinMmHg;
    private final int diastolicGrade3MinMmHg;
    private final int pulseLowBpm;
    private final int pulseHighBpm;
    private final int consecutiveAbnormalCount;
    private final int retestIntervalMinutes;

    private AppConfig(Builder b) {
        this.temperatureLowC = b.temperatureLowC;
        this.temperatureHighC = b.temperatureHighC;
        this.systolicGrade1MinMmHg = b.systolicGrade1MinMmHg;
        this.systolicGrade2MinMmHg = b.systolicGrade2MinMmHg;
        this.systolicGrade3MinMmHg = b.systolicGrade3MinMmHg;
        this.diastolicGrade1MinMmHg = b.diastolicGrade1MinMmHg;
        this.diastolicGrade2MinMmHg = b.diastolicGrade2MinMmHg;
        this.diastolicGrade3MinMmHg = b.diastolicGrade3MinMmHg;
        this.pulseLowBpm = b.pulseLowBpm;
        this.pulseHighBpm = b.pulseHighBpm;
        this.consecutiveAbnormalCount = b.consecutiveAbnormalCount;
        this.retestIntervalMinutes = b.retestIntervalMinutes;
    }

    public double getTemperatureLowC() { return temperatureLowC; }
    public double getTemperatureHighC() { return temperatureHighC; }
    public int getSystolicGrade1MinMmHg() { return systolicGrade1MinMmHg; }
    public int getSystolicGrade2MinMmHg() { return systolicGrade2MinMmHg; }
    public int getSystolicGrade3MinMmHg() { return systolicGrade3MinMmHg; }
    public int getDiastolicGrade1MinMmHg() { return diastolicGrade1MinMmHg; }
    public int getDiastolicGrade2MinMmHg() { return diastolicGrade2MinMmHg; }
    public int getDiastolicGrade3MinMmHg() { return diastolicGrade3MinMmHg; }
    public int getPulseLowBpm() { return pulseLowBpm; }
    public int getPulseHighBpm() { return pulseHighBpm; }
    public int getConsecutiveAbnormalCount() { return consecutiveAbnormalCount; }
    public int getRetestIntervalMinutes() { return retestIntervalMinutes; }

    public Builder toBuilder() { return new Builder(this); }
    public static Builder builder() { return new Builder(); }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppConfig)) return false;
        AppConfig that = (AppConfig) o;
        return Double.compare(that.temperatureLowC, temperatureLowC) == 0
                && Double.compare(that.temperatureHighC, temperatureHighC) == 0
                && systolicGrade1MinMmHg == that.systolicGrade1MinMmHg
                && systolicGrade2MinMmHg == that.systolicGrade2MinMmHg
                && systolicGrade3MinMmHg == that.systolicGrade3MinMmHg
                && diastolicGrade1MinMmHg == that.diastolicGrade1MinMmHg
                && diastolicGrade2MinMmHg == that.diastolicGrade2MinMmHg
                && diastolicGrade3MinMmHg == that.diastolicGrade3MinMmHg
                && pulseLowBpm == that.pulseLowBpm
                && pulseHighBpm == that.pulseHighBpm
                && consecutiveAbnormalCount == that.consecutiveAbnormalCount
                && retestIntervalMinutes == that.retestIntervalMinutes;
    }

    @Override
    public int hashCode() {
        int result = Double.hashCode(temperatureLowC);
        result = 31 * result + Double.hashCode(temperatureHighC);
        result = 31 * result + systolicGrade1MinMmHg;
        result = 31 * result + systolicGrade2MinMmHg;
        result = 31 * result + systolicGrade3MinMmHg;
        result = 31 * result + diastolicGrade1MinMmHg;
        result = 31 * result + diastolicGrade2MinMmHg;
        result = 31 * result + diastolicGrade3MinMmHg;
        result = 31 * result + pulseLowBpm;
        result = 31 * result + pulseHighBpm;
        result = 31 * result + consecutiveAbnormalCount;
        result = 31 * result + retestIntervalMinutes;
        return result;
    }

    @Override
    public String toString() {
        return "AppConfig{"
                + "temperatureLowC=" + temperatureLowC
                + ", temperatureHighC=" + temperatureHighC
                + ", systolicGrade1MinMmHg=" + systolicGrade1MinMmHg
                + ", systolicGrade2MinMmHg=" + systolicGrade2MinMmHg
                + ", systolicGrade3MinMmHg=" + systolicGrade3MinMmHg
                + ", diastolicGrade1MinMmHg=" + diastolicGrade1MinMmHg
                + ", diastolicGrade2MinMmHg=" + diastolicGrade2MinMmHg
                + ", diastolicGrade3MinMmHg=" + diastolicGrade3MinMmHg
                + ", pulseLowBpm=" + pulseLowBpm
                + ", pulseHighBpm=" + pulseHighBpm
                + ", consecutiveAbnormalCount=" + consecutiveAbnormalCount
                + ", retestIntervalMinutes=" + retestIntervalMinutes
                + '}';
    }

    public static final class Builder {
        private double temperatureLowC = ConfigDefaults.TEMPERATURE_LOW_C;
        private double temperatureHighC = ConfigDefaults.TEMPERATURE_HIGH_C;
        private int systolicGrade1MinMmHg = ConfigDefaults.SYSTOLIC_GRADE1_MIN_MMHG;
        private int systolicGrade2MinMmHg = ConfigDefaults.SYSTOLIC_GRADE2_MIN_MMHG;
        private int systolicGrade3MinMmHg = ConfigDefaults.SYSTOLIC_GRADE3_MIN_MMHG;
        private int diastolicGrade1MinMmHg = ConfigDefaults.DIASTOLIC_GRADE1_MIN_MMHG;
        private int diastolicGrade2MinMmHg = ConfigDefaults.DIASTOLIC_GRADE2_MIN_MMHG;
        private int diastolicGrade3MinMmHg = ConfigDefaults.DIASTOLIC_GRADE3_MIN_MMHG;
        private int pulseLowBpm = ConfigDefaults.PULSE_LOW_BPM;
        private int pulseHighBpm = ConfigDefaults.PULSE_HIGH_BPM;
        private int consecutiveAbnormalCount = ConfigDefaults.CONSECUTIVE_ABNORMAL_COUNT;
        private int retestIntervalMinutes = ConfigDefaults.RETEST_INTERVAL_MINUTES;

        public Builder() {
        }

        public Builder(AppConfig source) {
            this.temperatureLowC = source.temperatureLowC;
            this.temperatureHighC = source.temperatureHighC;
            this.systolicGrade1MinMmHg = source.systolicGrade1MinMmHg;
            this.systolicGrade2MinMmHg = source.systolicGrade2MinMmHg;
            this.systolicGrade3MinMmHg = source.systolicGrade3MinMmHg;
            this.diastolicGrade1MinMmHg = source.diastolicGrade1MinMmHg;
            this.diastolicGrade2MinMmHg = source.diastolicGrade2MinMmHg;
            this.diastolicGrade3MinMmHg = source.diastolicGrade3MinMmHg;
            this.pulseLowBpm = source.pulseLowBpm;
            this.pulseHighBpm = source.pulseHighBpm;
            this.consecutiveAbnormalCount = source.consecutiveAbnormalCount;
            this.retestIntervalMinutes = source.retestIntervalMinutes;
        }

        public Builder temperatureLowC(double value) { this.temperatureLowC = value; return this; }
        public Builder temperatureHighC(double value) { this.temperatureHighC = value; return this; }
        public Builder systolicGrade1MinMmHg(int value) { this.systolicGrade1MinMmHg = value; return this; }
        public Builder systolicGrade2MinMmHg(int value) { this.systolicGrade2MinMmHg = value; return this; }
        public Builder systolicGrade3MinMmHg(int value) { this.systolicGrade3MinMmHg = value; return this; }
        public Builder diastolicGrade1MinMmHg(int value) { this.diastolicGrade1MinMmHg = value; return this; }
        public Builder diastolicGrade2MinMmHg(int value) { this.diastolicGrade2MinMmHg = value; return this; }
        public Builder diastolicGrade3MinMmHg(int value) { this.diastolicGrade3MinMmHg = value; return this; }
        public Builder pulseLowBpm(int value) { this.pulseLowBpm = value; return this; }
        public Builder pulseHighBpm(int value) { this.pulseHighBpm = value; return this; }
        public Builder consecutiveAbnormalCount(int value) { this.consecutiveAbnormalCount = value; return this; }
        public Builder retestIntervalMinutes(int value) { this.retestIntervalMinutes = value; return this; }

        public AppConfig build() { return new AppConfig(this); }
    }
}

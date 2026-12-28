package com.leyutek.nibpmonitor.data;

/**
 * One waveform sample. {@code offsetMs} is relative to the measurement start,
 * {@code sampleIndex} starts at zero independently for every channel.
 */
public final class WaveformSample {
    public static final String CHANNEL_TEMP1 = "TEMP1";
    public static final String CHANNEL_TEMP2 = "TEMP2";
    public static final String CHANNEL_CUFF = "CUFF";

    private final long id;
    private final long measurementId;
    private final String channel;
    private final int sampleIndex;
    private final long offsetMs;
    private final double value;

    private WaveformSample(Builder b) {
        this.id = b.id;
        this.measurementId = b.measurementId;
        this.channel = b.channel;
        this.sampleIndex = b.sampleIndex;
        this.offsetMs = b.offsetMs;
        this.value = b.value;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Builder toBuilder() {
        return new Builder(this);
    }

    public long getId() { return id; }
    public long getMeasurementId() { return measurementId; }
    public String getChannel() { return channel; }
    public int getSampleIndex() { return sampleIndex; }
    public long getOffsetMs() { return offsetMs; }
    public double getValue() { return value; }

    @Override
    public String toString() {
        return "WaveformSample{" +
                "id=" + id +
                ", measurementId=" + measurementId +
                ", channel='" + channel + '\'' +
                ", sampleIndex=" + sampleIndex +
                ", offsetMs=" + offsetMs +
                ", value=" + value +
                '}';
    }

    public static final class Builder {
        private long id;
        private long measurementId;
        private String channel;
        private int sampleIndex;
        private long offsetMs;
        private double value;

        private Builder() {
        }

        private Builder(WaveformSample source) {
            this.id = source.id;
            this.measurementId = source.measurementId;
            this.channel = source.channel;
            this.sampleIndex = source.sampleIndex;
            this.offsetMs = source.offsetMs;
            this.value = source.value;
        }

        public Builder id(long value) { this.id = value; return this; }
        public Builder measurementId(long value) { this.measurementId = value; return this; }
        public Builder channel(String value) { this.channel = value; return this; }
        public Builder sampleIndex(int value) { this.sampleIndex = value; return this; }
        public Builder offsetMs(long value) { this.offsetMs = value; return this; }
        public Builder value(double value) { this.value = value; return this; }

        public WaveformSample build() {
            return new WaveformSample(this);
        }
    }
}

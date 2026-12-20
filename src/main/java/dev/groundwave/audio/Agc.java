package dev.groundwave.audio;

public final class Agc {
    private final double attack;
    private final double release;
    private final double maxGain;
    private double envelope = 0.05;

    public Agc(double attackMs, double releaseMs, double maxGain) {
        this.attack = Agc.coefficient(attackMs);
        this.release = Agc.coefficient(releaseMs);
        this.maxGain = maxGain;
    }

    private static double coefficient(double ms) {
        return -Math.expm1(-1000.0 / (16000.0 * ms));
    }

    public double apply(double sample) {
        double amplitude = Math.abs(sample);
        this.envelope += (amplitude - this.envelope) * (amplitude > this.envelope ? this.attack : this.release);
        return Math.clamp(sample * Math.min(this.maxGain, 0.22 / Math.max(this.envelope, 0.005)), -0.91, 0.91);
    }
}

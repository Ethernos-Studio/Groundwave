package dev.groundwave.audio;

public final class Agc {
	private final double attack;
	private final double release;
	private final double maxGain;
	private final int sampleRate;
	private double envelope = 0.05;

	public Agc(double attackMs, double releaseMs, double maxGain) {
		this(attackMs, releaseMs, maxGain, 16_000);
	}

	public Agc(double attackMs, double releaseMs, double maxGain, int sampleRate) {
		if (sampleRate <= 0) throw new IllegalArgumentException("sample rate must be positive");
		this.sampleRate = sampleRate;
		this.attack = Agc.coefficient(attackMs, sampleRate);
		this.release = Agc.coefficient(releaseMs, sampleRate);
		this.maxGain = maxGain;
	}

	private static double coefficient(double ms, int sampleRate) {
		return -Math.expm1(-1000.0 / (sampleRate * ms));
	}

    public double apply(double sample) {
        double amplitude = Math.abs(sample);
        this.envelope += (amplitude - this.envelope) * (amplitude > this.envelope ? this.attack : this.release);
        return Math.clamp(sample * Math.min(this.maxGain, 0.22 / Math.max(this.envelope, 0.005)), -0.91, 0.91);
    }
}

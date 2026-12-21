package dev.groundwave.core.signal;

/**
 * Stateful FM modulator. A continuous carrier phase is required across
 * per-tick audio frames; resetting phase at every frame boundary creates a
 * periodic click/buzz (very audible on a held test tone and fatal to SSTV).
 */
public final class FmModulator {
	private double phase;

	public Complex[] modulate(double[] audio, double sampleRate, double deviationHz, double offsetHz) {
		Complex[] out = new Complex[audio.length];
		for (int i = 0; i < audio.length; i++) {
			phase += 2.0 * Math.PI * (deviationHz * audio[i] + offsetHz) / sampleRate;
			if (phase >= Math.TAU) phase %= Math.TAU;
			out[i] = Complex.expJ(phase);
		}
		return out;
	}

	public double phase() {
		return phase;
	}

	public void reset() {
		phase = 0.0;
	}
}

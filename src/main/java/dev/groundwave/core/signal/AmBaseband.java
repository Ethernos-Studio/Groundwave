package dev.groundwave.core.signal;

/** Double-sideband full-carrier AM complex-baseband modulator/envelope detector. */
public final class AmBaseband {
	private AmBaseband() {
	}

	public static Complex[] modulate(double[] audio, double sampleRate, double offsetHz, double modulationIndex) {
		Complex[] out = new Complex[audio.length];
		double phase = 0.0;
		for (int i = 0; i < audio.length; i++) {
			double envelope = Math.max(0.0, 1.0 + modulationIndex * audio[i]);
			out[i] = Complex.expJ(phase).scale(envelope);
			phase += 2.0 * Math.PI * offsetHz / sampleRate;
		}
		return out;
	}

	public static double[] demodulate(Complex[] baseband, double modulationIndex) {
		double[] out = new double[baseband.length];
		for (int i = 0; i < baseband.length; i++) {
			out[i] = (baseband[i].abs() - 1.0) / modulationIndex;
		}
		return out;
	}
}

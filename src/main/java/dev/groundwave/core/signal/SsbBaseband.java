package dev.groundwave.core.signal;

/**
 * Analytic-signal SSB modulator/demodulator for a complex baseband stream.
 * USB uses the analytic signal (positive audio frequencies); LSB uses its
 * conjugate. This is the same mathematical path described in VARadio's M1
 * ("麦克风 → 希尔伯特变换取解析信号 → 复包络"). FFT processing is block based
 * and zero-pads to the next power of two.
 */
public final class SsbBaseband {
	private SsbBaseband() {
	}

	public static Complex[] modulate(double[] audio, double sampleRate, double offsetHz, boolean upper) {
		Complex[] analytic = analytic(audio);
		Complex[] out = new Complex[audio.length];
		double phase = 0.0;
		for (int i = 0; i < out.length; i++) {
			Complex carrier = Complex.expJ(phase);
			Complex a = upper ? analytic[i] : analytic[i].conjugate();
			out[i] = a.multiply(carrier);
			phase += 2.0 * Math.PI * offsetHz / sampleRate;
		}
		return out;
	}

	/** Multiply down to zero offset and take the real (audio) component. */
	public static double[] demodulate(Complex[] baseband, double sampleRate, double offsetHz) {
		double[] out = new double[baseband.length];
		double phase = 0.0;
		for (int i = 0; i < out.length; i++) {
			out[i] = baseband[i].multiply(Complex.expJ(-phase)).re();
			phase += 2.0 * Math.PI * offsetHz / sampleRate;
		}
		return out;
	}

	/** Analytic signal x + j·Hilbert(x) using a zero-padded FFT Hilbert pair. */
	public static Complex[] analytic(double[] audio) {
		int n = 1;
		while (n < audio.length) {
			n <<= 1;
		}
		Complex[] spectrum = new Complex[n];
		for (int i = 0; i < n; i++) {
			spectrum[i] = new Complex(i < audio.length ? audio[i] : 0.0, 0.0);
		}
		Fft.transform(spectrum);
		// Keep the positive-frequency half of the two-sided real spectrum
		// (DC and Nyquist stay real at full weight).
		for (int k = 1; k < n / 2; k++) {
			spectrum[k] = spectrum[k].scale(2.0);
		}
		for (int k = n / 2 + 1; k < n; k++) {
			spectrum[k] = Complex.ZERO;
		}
		inverse(spectrum);
		Complex[] out = new Complex[audio.length];
		// The inverse FFT convention used above leaves the Hilbert imag part
		// inverted relative to the x + j H(x) analytic signal; conjugate it.
		for (int i = 0; i < out.length; i++) {
			out[i] = new Complex(spectrum[i].re(), -spectrum[i].im());
		}
		return out;
	}

	private static void inverse(Complex[] values) {
		for (int i = 0; i < values.length; i++) {
			values[i] = values[i].conjugate();
		}
		Fft.transform(values);
		double scale = 1.0 / values.length;
		for (int i = 0; i < values.length; i++) {
			values[i] = values[i].conjugate().scale(scale);
		}
	}
}

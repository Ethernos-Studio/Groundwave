package dev.groundwave.audio;

/** Small dependency-free linear resampler for adapter boundaries (e.g. 48 kHz -> 16 kHz). */
public final class AudioResampler {
	private AudioResampler() {
	}

	public static double[] linear(double[] input, int outputLength) {
		if (outputLength <= 0) return new double[0];
		if (input == null || input.length == 0) return new double[outputLength];
		double[] output = new double[outputLength];
		if (input.length == 1) {
			java.util.Arrays.fill(output, input[0]);
			return output;
		}
		// Frame-stream resampling must preserve the clock at frame boundaries.
		// Using (input.length - 1)/(output.length - 1) makes a 2400→800 frame
		// advance 3.0025 input samples per output sample and then jump back to
		// input[0] on the next frame: a phase glitch every 50 ms, fatal to SSTV.
		double scale = input.length / (double)outputLength;
		for (int i = 0; i < outputLength; i++) {
			double position = i * scale;
			int left = (int)Math.floor(position);
			int right = Math.min(input.length - 1, left + 1);
			double fraction = position - left;
			output[i] = input[left] * (1.0 - fraction) + input[right] * fraction;
		}
		return output;
	}
}

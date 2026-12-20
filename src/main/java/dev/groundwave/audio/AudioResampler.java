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
		double scale = (input.length - 1.0) / Math.max(1, outputLength - 1.0);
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

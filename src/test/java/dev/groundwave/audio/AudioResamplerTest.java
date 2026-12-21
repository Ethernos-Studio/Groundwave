package dev.groundwave.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AudioResamplerTest {
	@Test
	void frameClockDoesNotJumpAtTheBoundary() {
		double[] input = new double[2400];
		for (int i = 0; i < input.length; i++) input[i] = i;
		double[] output = AudioResampler.linear(input, 800);
		assertEquals(0.0, output[0], 1.0e-9);
		assertEquals(3.0, output[1], 1.0e-9);
		assertEquals(2397.0, output[799], 1.0e-9);
	}
}

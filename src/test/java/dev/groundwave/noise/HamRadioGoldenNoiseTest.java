package dev.groundwave.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Golden values from HamRadio 3.1.0 ReceiverNoise.floor on 2026-12-20. */
class HamRadioGoldenNoiseTest {
	private static void close(double expected, double actual) {
		assertEquals(expected, actual, 1.0e-5);
	}

	@Test
	void p372FloorsMatchHamRadioVectors() {
		close(-95.678831, ReceiverNoise.floor(3_500_000L, 2400, 0, 0.0, 0.0, 0.0));
		close(-94.038888, ReceiverNoise.floor(3_500_000L, 2400, 0, 1.0, 0.0, 0.0));
		close(-87.521014, ReceiverNoise.floor(3_500_000L, 2400, 1, 0.0, 0.0, 0.0));
		close(-78.405052, ReceiverNoise.floor(3_500_000L, 2400, 3, 0.0, 0.0, 0.0));
		close(-87.720031, ReceiverNoise.floor(3_500_000L, 15000, 0, 0.0, 0.0, 0.0));
		close(-70.446251, ReceiverNoise.floor(3_500_000L, 15000, 3, 0.0, 0.0, 0.0));
	}
}

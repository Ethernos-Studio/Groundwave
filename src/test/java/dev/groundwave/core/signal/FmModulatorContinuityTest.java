package dev.groundwave.core.signal;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FmModulatorContinuityTest {
	@Test
	void carrierPhaseIsContinuousAcrossAudioFrames() {
		FmModulator modulator = new FmModulator();
		double[] first = new double[2400];
		double[] second = new double[2400];
		java.util.Arrays.fill(first, 0.25);
		java.util.Arrays.fill(second, 0.25);
		Complex[] a = modulator.modulate(first, 48_000, 5_000, 0);
		Complex[] b = modulator.modulate(second, 48_000, 5_000, 0);
		Complex[] joined = new Complex[a.length + b.length];
		System.arraycopy(a, 0, joined, 0, a.length);
		System.arraycopy(b, 0, joined, a.length, b.length);
		double[] audio = FmBaseband.discriminate(joined, 48_000, 5_000);
		assertEquals(0.25, audio[a.length], 1.0e-6);
	}
}

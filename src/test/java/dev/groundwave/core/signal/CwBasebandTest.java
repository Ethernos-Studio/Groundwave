package dev.groundwave.core.signal;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class CwBasebandTest {
	@Test
	void keyedCarrierProducesSidetoneAndAttackReleaseRamp() {
		int n = 2400;
		double[] keying = new double[n];
		for (int i = 0; i < 1200; i++) keying[i] = 1.0;
		Complex[] signal = CwBaseband.modulate(keying, 48_000.0, 0.0);
		double[] audio = CwBaseband.demodulate(signal, 48_000.0, CwBaseband.SIDETONE_HZ);
		double keyed = rms(audio, 200, 1200);
		double released = rms(audio, 2100, 2400);
		assertTrue(keyed > 0.1);
		assertTrue(released < keyed * 0.2);
		assertTrue(signal[0].abs() < signal[200].abs());
	}

	private static double rms(double[] x, int from, int to) {
		double sum = 0.0;
		for (int i = from; i < to; i++) sum += x[i] * x[i];
		return Math.sqrt(sum / (to - from));
	}
}

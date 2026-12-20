package dev.groundwave.core.signal;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AmBasebandTest {
	@Test
	void amEnvelopeRecoversAudio() {
		int n = 1024;
		double fs = 48_000.0;
		double[] audio = new double[n];
		for (int i = 0; i < n; i++) {
			audio[i] = 0.5 * Math.sin(2.0 * Math.PI * 500.0 * i / fs);
		}
		Complex[] baseband = AmBaseband.modulate(audio, fs, 2500.0, 0.8);
		double[] recovered = AmBaseband.demodulate(baseband, 0.8);
		double error = 0.0;
		for (int i = 0; i < n; i++) {
			error = Math.max(error, Math.abs(recovered[i] - audio[i]));
		}
		assertTrue(error < 1.0e-9);
	}
}

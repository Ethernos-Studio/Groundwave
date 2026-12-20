package dev.groundwave.core.signal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SsbBasebandTest {
	private static final double FS = 48_000.0;

	@Test
	void analyticSignalCarriesPositiveAudioFrequency() {
		int n = 1024;
		double[] audio = new double[n];
		for (int i = 0; i < n; i++) {
			audio[i] = Math.cos(2.0 * Math.PI * 984.375 * i / FS);
		}
		Complex[] z = SsbBaseband.analytic(audio);
		// Ignore the FFT block edge; away from it z is a positive-frequency phasor.
		double errorRe = 0.0;
		double errorIm = 0.0;
		for (int i = 200; i < n - 200; i++) {
			errorRe = Math.max(errorRe, Math.abs(z[i].re() - Math.cos(2.0 * Math.PI * 984.375 * i / FS)));
			errorIm = Math.max(errorIm, Math.abs(z[i].im() - Math.sin(2.0 * Math.PI * 984.375 * i / FS)));
		}
		assertTrue(errorRe < 1.0e-6);
		assertTrue(errorIm < 1.0e-6);
	}

	@Test
	void usbAndLsbAreConjugateSidebandsAndRecoverAudio() {
		int n = 1024;
		double[] audio = new double[n];
		for (int i = 0; i < n; i++) {
			audio[i] = 0.5 * Math.sin(2.0 * Math.PI * 984.375 * i / FS);
		}
		Complex[] usb = SsbBaseband.modulate(audio, FS, 2500.0, true);
		double[] recovered = SsbBaseband.demodulate(usb, FS, 2500.0);
		double error = 0.0;
		for (int i = 200; i < n - 200; i++) {
			error = Math.max(error, Math.abs(recovered[i] - audio[i]));
		}
		assertTrue(error < 1.0e-6);
		Complex[] usb0 = SsbBaseband.modulate(audio, FS, 0.0, true);
		Complex[] lsb0 = SsbBaseband.modulate(audio, FS, 0.0, false);
		for (int i = 0; i < n; i++) {
			assertEquals(usb0[i].re(), lsb0[i].re(), 1.0e-9);
			assertEquals(usb0[i].im(), -lsb0[i].im(), 1.0e-9);
		}
	}
}

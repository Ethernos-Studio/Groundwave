package dev.groundwave.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class AudioCompatibilityTest {
	@Test
	void agcAndCwEnvelopeStayBounded() {
		Agc agc = new Agc(5, 100, 100);
		double out = 0.0;
		for (int i = 0; i < 100; i++) out = agc.apply(0.5 * Math.sin(i * 0.1));
		assertTrue(Math.abs(out) <= 0.91);
		assertTrue(Math.abs(agc.apply(5.0)) <= 0.91);
		CwTone cw = new CwTone();
		double peak = 0.0;
		for (int i = 0; i < 400; i++) {
			double sample = cw.sample(i < 200, 0.5);
			if (i < 200) peak = Math.max(peak, Math.abs(sample));
		}
		assertTrue(cw.ringing());
		assertTrue(peak > 1.0e-4);
	}

	@Test
	void ifFilterPassesInBandToneAndAttenuatesOutOfBandTone() {
		IfFilter filter = new IfFilter();
		filter.band(300, 3000);
		double passed = toneRms(filter, 1000);
		IfFilter high = new IfFilter();
		high.band(300, 3000);
		double rejected = toneRms(high, 5000);
		assertTrue(passed > rejected * 2.0);
	}

	private static double toneRms(IfFilter filter, double hz) {
		double sum = 0.0;
		for (int i = 0; i < 4000; i++) {
			double phase = 2.0 * Math.PI * hz * i / 16000.0;
			double v = filter.real(Math.cos(phase), Math.sin(phase));
			if (i > 2000) sum += v * v;
		}
		return Math.sqrt(sum / 2000.0);
	}

	@Test
	void hilbertSsbMixerAndChannelRulesAreDeterministic() {
		Hilbert hilbert = new Hilbert();
		for (int i = 0; i < 200; i++) hilbert.push(Math.sin(i * 0.25));
		assertTrue(Double.isFinite(hilbert.real()) && Double.isFinite(hilbert.imag()));
		ChannelNoise a = new ChannelNoise(7L);
		ChannelNoise b = new ChannelNoise(7L);
		double[] x = new double[8];
		double[] y = new double[8];
		for (int i = 0; i < x.length; i++) {
			x[i] = a.microphone(0.1, 0.01, 0.0);
			y[i] = b.microphone(0.1, 0.01, 0.0);
		}
		assertTrue(Arrays.equals(x, y));
		assertTrue(ComplexMixer.allowed(1050.0));
		assertTrue(!ComplexMixer.allowed(1051.0));
		assertTrue(ChannelRules.pass(1000, 2400));
		assertTrue(!ChannelRules.pass(2000, 2400));
		assertEquals((float)(0.006 * Math.pow(10.0, -0.3)), ChannelRules.gain(-116.0), 1.0e-9);
	}
}

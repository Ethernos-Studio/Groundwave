package dev.groundwave.rf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TunerMatchGoldenTest {
	private static void close(double expected, double actual) {
		assertEquals(expected, actual, Math.max(1.0e-5, Math.abs(expected) * 1.0e-9));
	}

	@Test
	void impedanceSwrAndReflectionMatchHamRadio() {
		TunerMatch.Z z = TunerMatch.impedance("gp", 7_000_000L, 7_100_000L, 10.0, 0.5, 0.2);
		close(42.539262140, z.r());
		close(-18.306312669, z.x());
		close(0.209559084, TunerMatch.gamma(z));
		close(1.530233393, TunerMatch.swr(TunerMatch.gamma(z)));
		close(0.105028338, TunerMatch.feed(z, 3.0));
		TunerMatch.Reflection v = TunerMatch.vector(z, 3.0, 7_000_000L, 10L);
		close(0.058019792, v.re());
		close(0.087548018, v.im());
		close(1.46, TunerMatch.swr("horizontal_dipole", 7_100_000L, 7_100_000L));
		close(2.393609703, TunerMatch.swr("yagi", 7_000_000L, 7_100_000L));
		close(0.344, TunerMatch.needle(0.2, 1.0));
	}

	@Test
	void hfMatchWindowIsNarrowAndInsertionLossIsBounded() {
		assertTrue(TunerMatch.matched(7_030_000L, 7_030_000L, 1.2));
		assertTrue(TunerMatch.matched(7_030_300L, 7_030_000L, 1.2));
		assertFalse(TunerMatch.matched(7_040_000L, 7_030_000L, 1.2));
		assertTrue(TunerMatch.matched(7_030_000L, 7_030_000L, 6.0));
		assertFalse(TunerMatch.matched(7_030_000L, 7_030_000L, 10.1));
		assertEquals(0.5, TunerMatch.insertionLossDb(1.0), 1e-9);
		assertTrue(TunerMatch.insertionLossDb(10.0) > 0.5);
		assertTrue(TunerMatch.insertionLossDb(1000.0) <= 1.5);
	}
}

package dev.groundwave.orbit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

/** Golden values from HamRadio 3.1.0 Orbit.omm/km/look (2026-12-20). */
class OrbitGoldenTest {
	private static final Instant EPOCH = Instant.parse("2026-12-20T12:00:00Z");
	private static final Orbit ORBIT = Orbit.omm(25544, EPOCH, 15.5, 0.0005, 51.6,
		120.0, 90.0, 0.0, 0.0001, 0.00001, 0.0000001);

	private static void close(double expected, double actual) {
		assertEquals(expected, actual, Math.max(1.0e-5, Math.abs(expected) * 1.0e-9));
	}

	@Test
	void sgp4PositionAndLookMatchHamRadio() {
		assertEquals(1797768000L, ORBIT.epoch());
		long[] deltas = {0, 600, 3600, 43200};
		double[][] positions = {
			{-3651.110800856, -2107.969803715, 5315.388741554},
			{-717.417859057, -5330.123693419, 4140.166796870},
			{-450.437821014, 5961.222052957, -3241.559877186},
			{-3249.571600767, 5965.979520606, 157.968074796}
		};
		double[][] looks = {
			{301.865822923, -14.196563422, 4393.111121356},
			{227.090032901, 14.858808106, 1222.450446920},
			{28.255024920, -80.478981045, 13004.178202224},
			{141.012147411, -21.426653140, 5622.964917407}
		};
		for (int i = 0; i < deltas.length; i++) {
			long utc = ORBIT.epoch() + deltas[i];
			double[] km = ORBIT.km(utc);
			assertNotNull(km);
			for (int j = 0; j < 3; j++) close(positions[i][j], km[j]);
			Orbit.Look look = ORBIT.look(utc, new Orbit.Observer(45.0, 0.0, 0.0));
			assertNotNull(look);
			close(looks[i][0], look.az());
			close(looks[i][1], look.el());
			close(looks[i][2], look.range());
		}
		assertTrue(ORBIT.sunlight(ORBIT.epoch()));
	}
}

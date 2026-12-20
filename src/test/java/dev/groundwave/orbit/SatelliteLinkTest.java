package dev.groundwave.orbit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class SatelliteLinkTest {
	private static final Orbit ORBIT = Orbit.omm(25544, Instant.parse("2026-12-20T12:00:00Z"),
		15.5, 0.0005, 51.6, 120.0, 90.0, 0.0, 0.0001, 0.00001, 0.0000001);
	private static final Orbit.Observer OBSERVER = new Orbit.Observer(45.0, 0.0, 0.0);

	@Test
	void belowHorizonIsInvisibleAndAboveHorizonHasSlantLossAndDoppler() {
		long epoch = ORBIT.epoch();
		SatelliteLink.Report below = SatelliteLink.evaluate(ORBIT, OBSERVER, epoch, 145_500_000.0);
		assertFalse(below.visible());
		assertTrue(below.elevationDeg() < 0.0);

		SatelliteLink.Report above = SatelliteLink.evaluate(ORBIT, OBSERVER, epoch + 600, 145_500_000.0);
		assertTrue(above.visible());
		assertTrue(above.elevationDeg() > 0.0);
		assertTrue(above.rangeKm() > 200.0 && above.rangeKm() < 3000.0);
		assertTrue(above.slantLossDb() > 100.0);
		assertTrue(Double.isFinite(above.dopplerHz()));
		assertTrue(Math.abs(above.dopplerHz()) > 1.0);
		assertEquals(14.858808106, above.elevationDeg(), 1.0e-6);
	}
}

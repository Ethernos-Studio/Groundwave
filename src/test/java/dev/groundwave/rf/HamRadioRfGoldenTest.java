package dev.groundwave.rf;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.groundwave.propagation.RfDetail;
import org.junit.jupiter.api.Test;

/** Golden values from HamRadio 3.1.0 RadioPhysics/RfDetail (2026-12-20). */
class HamRadioRfGoldenTest {
	private static void close(double expected, double actual) {
		assertEquals(expected, actual, Math.max(1.0e-5, Math.abs(expected) * 1.0e-9));
	}

	@Test
	void radioPhysicsVectorsMatchHamRadio() {
		close(109.349760800, RadioPhysics.freeSpace(7.0, 1_000_000.0));
		close(75.705059866, RadioPhysics.freeSpace(145.5, 1000.0));
		close(100.406600173, RadioPhysics.freeSpace(50.0, 50_000.0));
		close(0.843012572, RadioPhysics.coax(145.5, 10));
		close(0.190175548, RadioPhysics.coax(7.0, 10));
		close(2.300692484, RadioPhysics.coax(1000.0, 10));
		close(2.15, RadioPhysics.dipole(0.0));
		close(0.389087409, RadioPhysics.dipole(0.5));
		close(-16.916490419, RadioPhysics.dipole(0.99));
		close(-28.0, RadioPhysics.dipole(1.0));
		close(-13.979400087, RadioPhysics.yagi(0.0, false));
		close(-1.788141174, RadioPhysics.yagi(0.5, false));
		close(10.0, RadioPhysics.yagi(1.0, false));
		close(6.0, RadioPhysics.yagi(1.0, true));
		close(142.390909750, RadioPhysics.skywave(7.0, 1_000_000.0, true));
		close(1_000_000.0, RadioPhysics.skywave(7.0, 1_000_000.0, false));
		close(176.158465505, RadioPhysics.skywave(14.0, 3_000_000.0, true));
		close(139.116266825, RadioPhysics.skywave(3.5, 500_000.0, true));
	}

	@Test
	void surfaceAndRainVectorsMatchHamRadio() {
		close(3.461635814, RfDetail.bounce(RfDetail.Ground.SEA, 145.5, Math.toRadians(10.0)));
		close(5.227547941, RfDetail.bounce(RfDetail.Ground.FRESH, 145.5, Math.toRadians(10.0)));
		close(6.003159807, RfDetail.bounce(RfDetail.Ground.SOIL, 145.5, Math.toRadians(10.0)));
		close(6.348879564, RfDetail.bounce(RfDetail.Ground.DRY, 145.5, Math.toRadians(10.0)));
		close(6.844576234, RfDetail.bounce(RfDetail.Ground.BUILT, 145.5, Math.toRadians(10.0)));
		close(0.0, RfDetail.groundCorrection(RfDetail.Ground.SEA, 14.0, 50_000.0));
		close(1.158484546, RfDetail.groundCorrection(RfDetail.Ground.FRESH, 14.0, 50_000.0));
		close(6.277853917, RfDetail.groundCorrection(RfDetail.Ground.DRY, 14.0, 50_000.0));
		close(3.138926959, RfDetail.groundCorrection(RfDetail.Ground.BUILT, 14.0, 50_000.0));
		close(-3.446200463, RfDetail.twoRayDb(-6.0, 1234L, 0.5));
		close(8.706044529, RfDetail.rainLoss(24000.0, 10_000.0, false));
		close(41.265931408, RfDetail.rainLoss(24000.0, 10_000.0, true));
		close(0.0, RfDetail.rainLoss(5800.0, 10_000.0, true));
	}
}

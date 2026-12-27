package dev.groundwave.antenna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LegacyAntennaGeometryTest {
	@Test
	void yagisUseNecSwrTablesAcrossBothAmateurBands() {
		YagiGeometry u4v7 = YagiGeometry.aYU4V7_15();
		assertEquals(1.53, u4v7.swr50(145_500_000.0), 0.02);
		assertEquals(1.50, u4v7.swr50(435_000_000.0), 0.02);
		assertTrue(u4v7.swr50(144_000_000.0) < 2.0);
		assertTrue(u4v7.swr50(148_000_000.0) < 2.0);
		assertTrue(u4v7.swr50(430_000_000.0) < 2.0);
		assertTrue(u4v7.swr50(440_000_000.0) < 2.0);
		assertTrue(u4v7.swr50(300_000_000.0) > 2.0);

		assertTrue(YagiGeometry.aYU5V3_15().swr50(145_500_000.0) < 2.0);
		assertTrue(YagiGeometry.aYU5V3_15().swr50(435_000_000.0) < 2.0);
		assertTrue(YagiGeometry.aYU7V4_15().swr50(145_500_000.0) < 2.0);
		assertTrue(YagiGeometry.aYU7V4_15().swr50(435_000_000.0) < 2.0);
	}

	@Test
	void yagiPatternsHaveForwardGainAndSuppressedRearRadiation() {
		YagiGeometry u4v7 = YagiGeometry.aYU4V7_15();
		double forward = u4v7.gainDbiToward(145_500_000L, 0, 0, -10, 0, -1);
		double back = u4v7.gainDbiToward(145_500_000L, 0, 0, 10, 0, -1);
		assertTrue(forward > 8.5);
		assertTrue(forward - back > 10.0);
		// Rotating the Yagi east moves the main lobe with the beam vector.
		double east = u4v7.gainDbiToward(145_500_000L, 10, 0, 0, 1, 0);
		assertEquals(forward, east, 0.25);
		double uhf = u4v7.gainDbiToward(435_000_000L, 0, 0, -10, 0, -1);
		assertTrue(uhf > 8.5);
	}

	@Test
	void legacyGroundPlanesUseRealNecCurvesAndMatchData() {
		GroundPlaneGeometry gp144 = GroundPlaneGeometry.AGP_144;
		assertEquals(0.5152, gp144.elementLengthMeters(), 1.0e-6);
		assertEquals(4, gp144.radialCount());
		assertEquals(1.978, gp144.swr50(145_500_000.0), 0.01);
		assertTrue(gp144.gainDbi() > 3.0);
		GroundPlaneGeometry gp185 = GroundPlaneGeometry.AGP_185;
		assertEquals(5, gp185.radialCount());
		assertEquals(1.186, gp185.swr50(145_500_000.0), 0.01);
		assertEquals(93.65, gp185.matchingInductanceMicroHenries(), 0.01);
		assertTrue(gp185.gainDbi() > gp144.gainDbi());
	}

	@Test
	void whipAndRubberDuckHaveDistinctRealModels() {
		WhipGeometry whip = WhipGeometry.A_I_0487;
		assertEquals(1.67, whip.swr50(145_500_000.0), 0.01);
		assertTrue(whip.gainDbi() > 0.0);
		assertEquals(0.6, whip.radialLengthMeters(), 1.0e-6);
		WhipGeometry duck = WhipGeometry.A_B_0487;
		assertEquals(1.569, duck.swr50(145_500_000.0), 0.01);
		assertTrue(duck.gainDbi() < 0.0);
		assertEquals(293.22, duck.matchingInductanceMicroHenries(), 0.01);
		assertTrue(duck.gainDbiToward(1, 0, 0) > -20.0);
	}
}

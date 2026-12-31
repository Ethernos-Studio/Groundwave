package dev.groundwave.antenna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class HfAntennaGeometryTest {
	@Test void hfModelsAreDistinctNotRescaledVhf() {
		assertEquals(1.57, HfAntennaGeometry.FULL_DIPOLE_070.swr50(7_050_000.0), 0.05);
		assertTrue(HfAntennaGeometry.FAN_3B.swr50(7_050_000.0) < 1.5);
		assertEquals(2.07, HfAntennaGeometry.FAN_3B.swr50(14_200_000.0), 0.05);
		assertTrue(HfAntennaGeometry.FAN_3B.swr50(28_000_000.0) < 1.6);
		assertTrue(HfAntennaGeometry.FAN_3B.swr50(28_500_000.0) < 2.0);
		assertTrue(HfAntennaGeometry.FAN_3B.swr50(29_700_000.0) < 1.8);
		assertTrue(HfAntennaGeometry.LOADED_VERTICAL_070.swr50(7_200_000.0) > HfAntennaGeometry.GROUND_PLANE_070.swr50(7_200_000.0));
		assertTrue(HfAntennaGeometry.LOADED_VERTICAL_070.maxGainDbi(7_050_000.0) < 0.0);
		assertTrue(HfAntennaGeometry.FULL_DIPOLE_070.maxGainDbi(7_050_000.0) > 2.0);
		// Mounted patterns must actually depend on height (average-ground NEC grids).
		assertTrue(HfAntennaGeometry.FULL_DIPOLE_070.maxGainDbi(7_050_000.0, 20.0)
			> HfAntennaGeometry.FULL_DIPOLE_070.maxGainDbi(7_050_000.0, 10.0) + 0.5);
		assertTrue(HfAntennaGeometry.FAN_3B.maxGainDbi(28_500_000.0, 10.0) > 8.0);
		assertEquals(1.19, HfAntennaGeometry.INVERTED_V_070.swr50(7_050_000.0), 0.05);
		assertTrue(HfAntennaGeometry.END_FED_100.swr50(7_050_000.0) < 1.5);
		assertEquals(99.0, HfAntennaGeometry.FULL_DIPOLE_070.swr50(14_200_000.0), 1.0e-9);
	}

	@Test void invertedVAngleAdjustsSwrAndUsesAnglePattern() {
		HfAntennaGeometry iv = HfAntennaGeometry.INVERTED_V_070;
		assertEquals(1.24, iv.swr50(7_050_000.0, 20.0), 0.02);
		assertEquals(1.13, iv.swr50(7_050_000.0, 34.0), 0.02);
		assertEquals(1.19, iv.swr50(7_050_000.0, 36.0), 0.02);
		assertEquals(1.37, iv.swr50(7_050_000.0, 38.0), 0.02);
		// Angles outside supported band still report out-of-band SWR.
		assertEquals(99.0, iv.swr50(14_000_000.0, 34.0), 1.0e-9);
		// Angle-specific patterns are present and differ from each other.
		assertTrue(Math.abs(iv.ivGainDbiToward(7_050_000.0, 0, 5, -32, 20.0)
			- iv.ivGainDbiToward(7_050_000.0, 0, 5, -32, 38.0)) > 2.0);
	}
}

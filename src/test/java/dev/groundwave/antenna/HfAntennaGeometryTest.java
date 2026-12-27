package dev.groundwave.antenna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class HfAntennaGeometryTest {
	@Test void hfModelsAreDistinctNotRescaledVhf() {
		assertEquals(1.57, HfAntennaGeometry.FULL_DIPOLE_070.swr50(7_050_000.0), 0.05);
		assertTrue(HfAntennaGeometry.FAN_3B.swr50(7_050_000.0) < 1.5);
		assertTrue(HfAntennaGeometry.FAN_3B.swr50(28_500_000.0) < 2.0);
		assertTrue(HfAntennaGeometry.LOADED_VERTICAL_070.swr50(7_200_000.0) > HfAntennaGeometry.GROUND_PLANE_070.swr50(7_200_000.0));
		assertTrue(HfAntennaGeometry.LOADED_VERTICAL_070.maxGainDbi(7_050_000.0) < 0.0);
		assertTrue(HfAntennaGeometry.FULL_DIPOLE_070.maxGainDbi(7_050_000.0) > 2.0);
		assertTrue(HfAntennaGeometry.INVERTED_V_070.swr50(7_050_000.0) > 2.5);
		assertTrue(HfAntennaGeometry.END_FED_100.swr50(7_050_000.0) < 1.5);
		assertEquals(99.0, HfAntennaGeometry.FULL_DIPOLE_070.swr50(14_200_000.0), 1.0e-9);
	}
}

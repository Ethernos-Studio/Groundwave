package dev.groundwave.antenna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

class HfAntennaGeometryTest {
	@Test void hfModelsAreDistinctNotRescaledVhf() {
		assertEquals(1.46, HfAntennaGeometry.FULL_DIPOLE_070.swr50(7_050_000.0), 0.05);
		assertTrue(HfAntennaGeometry.FAN_3B.swr50(14_100_000.0) < 2.0);
		assertTrue(HfAntennaGeometry.LOADED_VERTICAL_070.swr50(7_200_000.0) > HfAntennaGeometry.GROUND_PLANE_070.swr50(7_200_000.0));
		assertTrue(HfAntennaGeometry.LOADED_VERTICAL_070.maxGainDbi(7_050_000.0) < 0.0);
		assertTrue(HfAntennaGeometry.FULL_DIPOLE_070.maxGainDbi(7_050_000.0) > 2.0);
	}
}

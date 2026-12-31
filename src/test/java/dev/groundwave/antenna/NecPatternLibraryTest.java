package dev.groundwave.antenna;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import org.junit.jupiter.api.Test;

class NecPatternLibraryTest {
	@Test
	void allSimulatedAntennaPatternsAreBundled() {
		Set<String> ids = NecPatternLibrary.ids();
		assertEquals(190, ids.size());
		for (String id : new String[]{
				"HF_DP_070@H10.0", "HF_IV_070", "HF_FD_3B@7.05@H10.0", "HF_FD_3B@14.2@H10.0", "HF_FD_3B@28.5@H10.0",
				"HF_EF_100@7.05", "HF_EF_100@28.5", "HF_LV_070", "HF_GP_070",
				"AGP_144", "AGP_185", "WHIP_0487", "RUBBER_DUCK_0487",
				"WHIP_MOUNT@H10.0", "YAGI_U4V7_15@145.5@H10.0", "YAGI_U4V7_15@435@H10.0",
				"YAGI_U5V3_15@145.5@H10.0", "YAGI_U5V3_15@435@H10.0",
				"YAGI_U7V4_15@145.5@H10.0", "YAGI_U7V4_15@435@H10.0"}) {
			assertNotNull(NecPatternLibrary.require(id), id);
		}
		assertEquals(181, NecPatternLibrary.require("YAGI_U4V7_15@145.5@H10.0").elevationCount());
		assertEquals(181, NecPatternLibrary.require("HF_DP_070@H10.0").elevationCount());
		assertEquals(181, NecPatternLibrary.require("HF_FD_3B@28.5@H10.0").elevationCount());
		assertEquals(181, NecPatternLibrary.require("WHIP_MOUNT@H10.0").elevationCount());
		assertEquals(37, NecPatternLibrary.require("HF_IV_070").elevationCount());
	}

	@Test
	void patternsCoverTheFullSphereAndHavePhysicalGainValues() {
		for (String id : NecPatternLibrary.ids()) {
			NecPattern pattern = NecPatternLibrary.require(id);
			assertTrue(pattern.maxGainDbi() > -20.0 && pattern.maxGainDbi() < 20.0, id + " max=" + pattern.maxGainDbi());
			assertTrue(pattern.gainDbi(0.0, 0.0) >= -120.0 && pattern.gainDbi(0.0, 0.0) <= 20.0, id);
			assertTrue(pattern.gainDbi(180.0, 0.0) >= -120.0 && pattern.gainDbi(180.0, 0.0) <= 20.0, id);
			assertTrue(pattern.gainDbi(0.0, -90.0) >= -120.0, id);
		}
	}

	@Test
	void directionalAntennaKeepsItsMainLobeInTheExpectedDirection() {
		NecPattern yagi = NecPatternLibrary.require("YAGI_U4V7_15@145.5@H10.0");
		assertTrue(yagi.gainDbi(0.0, 15.0) > yagi.gainDbi(180.0, 15.0) + 8.0);
		NecPattern dipole = NecPatternLibrary.require("HF_DP_070@H10.0");
		// At 30 degrees elevation the broadside/north gain is clearly above the end-fire/east value.
		assertTrue(dipole.gainDbi(0.0, 30.0) > dipole.gainDbi(90.0, 30.0) + 5.0);
	}
}

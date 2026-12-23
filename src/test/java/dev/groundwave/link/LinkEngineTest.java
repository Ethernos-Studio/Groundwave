package dev.groundwave.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.groundwave.space.NoiseEnvironment;
import dev.groundwave.space.SimpleVirtualWorld;
import dev.groundwave.space.TerrainProvider;
import dev.groundwave.space.Vector3;
import dev.groundwave.space.WorldClock;
import org.junit.jupiter.api.Test;

class LinkEngineTest {
	private static SimpleVirtualWorld world(long clock) {
		return new SimpleVirtualWorld(new WorldClock(clock), 45.0, 0.0, 1.0,
			TerrainProvider.flat(-60), NoiseEnvironment.RURAL);
	}

	@Test
	void hfLinkMatchesHamRadioBestPathAndReportsBudget() {
		SimpleVirtualWorld world = world(6000L);
		LinkRequest request = new LinkRequest(new Vector3(0, 64, 0), new Vector3(500_000, 64, 0),
			7_000_000L, 100.0);
		LinkReport report = LinkEngine.evaluate(world, request);
		assertTrue(report.supported());
		assertEquals("HF multi-layer", report.model());
		assertEquals(1, report.hops());
		assertEquals(127.116882691, report.pathLossDb(), 1.0e-4);
		assertTrue(report.noiseFloorDbm() < -70.0);
		assertEquals(report.receivedPowerDbm() - report.noiseFloorDbm(), report.snrDb(), 1.0e-9);
		assertTrue(report.explanation().contains("HF 1 hop"));
	}

	@Test
	void vhfLinkRunsTheFullTerrainAndSmoothEarthBudget() {
		SimpleVirtualWorld world = world(6000L);
		LinkRequest request = new LinkRequest(new Vector3(0, 68, 0), new Vector3(1000, 68, 0),
			145_500_000L, 5.0, 0.0, 0.0, 15_000, 0.0, 0.0);
		LinkReport report = LinkEngine.evaluate(world, request);
		assertTrue(report.supported());
		assertEquals("VHF/UHF", report.model());
		assertEquals(0, report.hops());
		assertTrue(report.pathLossDb() > 0.0);
		assertTrue(report.receivedPowerDbm() < 30.0);
		assertEquals(report.receivedPowerDbm() - report.noiseFloorDbm(), report.snrDb(), 1.0e-9);
		assertTrue(report.explanation().contains("P.526"));
	}

	@Test
	void invalidOrUnsupportedLinkReturnsExplicitReport() {
		LinkReport invalid = LinkEngine.evaluate(world(0), new LinkRequest(new Vector3(0, 0, 0),
			new Vector3(1, 0, 0), 7_000_000L, 0.0));
		assertTrue(!invalid.supported());
		assertTrue(invalid.explanation().contains("invalid"));
	}

	@Test
	void vhfDiffractionIsCappedAndNotDoubleCounted() {
		SimpleVirtualWorld world = world(6000L);
		LinkRequest far = new LinkRequest(new Vector3(0, -59, 0), new Vector3(100_000, -59, 0),
			145_500_000L, 5.0, 0.0, 0.0, 15_000, 0.0, 0.0);
		LinkReport report = LinkEngine.evaluate(world, far);
		assertTrue(report.supported());
		// FSPL at 100 km / 145.5 MHz is about 115.7 dB. Diffraction must not add
		// hundreds of dB on top of it.
		assertTrue(report.pathLossDb() < 220.0, "VHF loss is over-estimated: " + report.pathLossDb());
	}
}

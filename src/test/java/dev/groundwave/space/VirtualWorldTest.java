package dev.groundwave.space;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VirtualWorldTest {
	@Test
	void clockAdvancesDeterministicallyAndDaylightFollowsMinecraftTime() {
		WorldClock clock = new WorldClock(0L);
		assertTrue(clock.daylight());
		clock.setTicks(13000L);
		assertTrue(!clock.daylight());
		clock.advance();
		assertEquals(13001L, clock.ticks());
	}

	@Test
	void simpleWorldProducesFieldsFromCurrentClockAndTerrain() {
		WorldClock clock = new WorldClock(6000L);
		SimpleVirtualWorld world = new SimpleVirtualWorld(clock, 45.0, 0.0, 1.0,
			TerrainProvider.flat(-60), NoiseEnvironment.RURAL);
		assertEquals(-60, world.terrain().groundHeight(12, -34));
		assertEquals(6000L, world.ionosphere().clock());
		clock.advance(12000L);
		assertEquals(18000L, world.ionosphere().clock());
	}

	@Test
	void vectorMathIsMinecraftFree() {
		Vector3 a = new Vector3(0, 0, 0);
		Vector3 b = new Vector3(3, 4, 0);
		assertEquals(5.0, a.distanceTo(b), 1.0e-12);
		assertEquals(0.6, b.normalize().x(), 1.0e-12);
	}
}

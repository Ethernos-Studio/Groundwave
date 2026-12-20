package dev.groundwave.link;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.groundwave.space.NoiseEnvironment;
import dev.groundwave.space.ObstacleField;
import dev.groundwave.space.SimpleVirtualWorld;
import dev.groundwave.space.TerrainProvider;
import dev.groundwave.space.Vector3;
import dev.groundwave.space.WorldClock;
import org.junit.jupiter.api.Test;

class ObstacleLossTest {
	private record WithObstacles(SimpleVirtualWorld base, double extraDb) implements dev.groundwave.space.VirtualWorld {
		public WorldClock clock() { return base.clock(); }
		public dev.groundwave.ionosphere.Ionosphere.Field ionosphere() { return base.ionosphere(); }
		public TerrainProvider terrain() { return base.terrain(); }
		public NoiseEnvironment noiseEnvironment() { return base.noiseEnvironment(); }
		public ObstacleField obstacles() {
			return (tx, rx, hz) -> extraDb;
		}
	}

	@Test
	void obstacleFieldIsAddedToVhfPathLossOnly() {
		SimpleVirtualWorld world = new SimpleVirtualWorld(new WorldClock(6000), 45, 0, 1,
			TerrainProvider.flat(-60), NoiseEnvironment.RURAL);
		Vector3 tx = new Vector3(0, 68, 0);
		Vector3 rx = new Vector3(1000, 68, 0);
		LinkRequest request = new LinkRequest(tx, rx, 145_500_000L, 5.0);
		LinkReport clear = LinkEngine.evaluate(world, request);
		LinkReport blocked = LinkEngine.evaluate(new WithObstacles(world, 12.0), request);
		assertEquals(clear.pathLossDb() + 12.0, blocked.pathLossDb(), 1.0e-9);
		assertEquals(12.0, blocked.obstacleLossDb(), 1.0e-9);
	}
}

package dev.groundwave.space;

import dev.groundwave.ionosphere.Ionosphere;

/** Minimal deterministic world for tests, servers and mod adapters. */
public final class SimpleVirtualWorld implements VirtualWorld {
	private final WorldClock clock;
	private final double originLatitude;
	private final double originLongitude;
	private final double metersPerBlock;
	private final TerrainProvider terrain;
	private final NoiseEnvironment noiseEnvironment;

	public SimpleVirtualWorld(WorldClock clock, double originLatitude, double originLongitude,
			double metersPerBlock, TerrainProvider terrain, NoiseEnvironment noiseEnvironment) {
		this.clock = clock;
		this.originLatitude = originLatitude;
		this.originLongitude = originLongitude;
		this.metersPerBlock = metersPerBlock;
		this.terrain = terrain;
		this.noiseEnvironment = noiseEnvironment;
	}

	@Override
	public WorldClock clock() {
		return clock;
	}

	@Override
	public Ionosphere.Field ionosphere() {
		return new Ionosphere.Field(clock.ticks(), originLatitude, originLongitude, metersPerBlock);
	}

	@Override
	public TerrainProvider terrain() {
		return terrain;
	}

	@Override
	public NoiseEnvironment noiseEnvironment() {
		return noiseEnvironment;
	}
}

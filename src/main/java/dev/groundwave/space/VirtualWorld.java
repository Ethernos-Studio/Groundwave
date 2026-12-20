package dev.groundwave.space;

import dev.groundwave.ionosphere.Ionosphere;

/**
 * The Groundwave contract that a Minecraft mod adapts its world to. Groundwave
 * computes Earth geometry, ionosphere, terrain and noise from this interface
 * without importing Minecraft.
 */
public interface VirtualWorld {
	WorldClock clock();

	Ionosphere.Field ionosphere();

	TerrainProvider terrain();

	NoiseEnvironment noiseEnvironment();

	default ObstacleField obstacles() {
		return ObstacleField.NONE;
	}
}

package dev.groundwave.space;

import dev.groundwave.propagation.RfDetail;

/** Pure-Java terrain adapter: mods map Minecraft columns to heights and surface materials. */
public interface TerrainProvider {
	int groundHeight(int x, int z);

	default RfDetail.Ground surface(int x, int z) {
		return RfDetail.Ground.SOIL;
	}

	static TerrainProvider flat(int groundHeight) {
		return new TerrainProvider() {
			@Override
			public int groundHeight(int x, int z) {
				return groundHeight;
			}
		};
	}
}

package dev.groundwave.space;

/** Optional voxel/structure attenuation in addition to terrain diffraction. */
public interface ObstacleField {
	ObstacleField NONE = new ObstacleField() {
		@Override
		public double extraLossDb(Vector3 tx, Vector3 rx, double frequencyHz) {
			return 0.0;
		}
	};

	double extraLossDb(Vector3 tx, Vector3 rx, double frequencyHz);
}

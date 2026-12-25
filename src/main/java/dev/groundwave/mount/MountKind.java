package dev.groundwave.mount;

/** Mechanical limits for Skyfield antenna mounts (heights in metres). */
public enum MountKind {
	TRIPOD_127(1.27, -180, 180, -20, 90, false, true, false),
	TRIPOD_196(1.96, -180, 180, -20, 90, false, true, false),
	MOUNT_1M(1.0, -180, 180, -30, 90, false, true, false),
	MOUNT_2M(2.0, -180, 180, -30, 90, false, true, false),
	REMOTE_1M(1.0, -180, 180, -30, 90, false, true, true),
	REMOTE_2M(2.0, -180, 180, -30, 90, false, true, true),
	SMALL_BASE(0.0, -180, 180, 0, 0, true, false, false);

	public final double maxHeightMeters;
	public final float minYawDeg, maxYawDeg, minPitchDeg, maxPitchDeg;
	public final boolean whipOnly, heightAdjustable, remotelyControlled;

	MountKind(double maxHeightMeters, float minYawDeg, float maxYawDeg, float minPitchDeg, float maxPitchDeg,
			boolean whipOnly, boolean heightAdjustable, boolean remotelyControlled) {
		this.maxHeightMeters = maxHeightMeters;
		this.minYawDeg = minYawDeg;
		this.maxYawDeg = maxYawDeg;
		this.minPitchDeg = minPitchDeg;
		this.maxPitchDeg = maxPitchDeg;
		this.whipOnly = whipOnly;
		this.heightAdjustable = heightAdjustable;
		this.remotelyControlled = remotelyControlled;
	}

	public float clampYaw(float yaw) { return Math.clamp(yaw, minYawDeg, maxYawDeg); }
	public float clampPitch(float pitch) { return Math.clamp(pitch, minPitchDeg, maxPitchDeg); }
	public float clampHeight(float heightMeters) {
		return (float)Math.clamp(heightMeters, 0.0, heightAdjustable ? maxHeightMeters : 0.0);
	}

	public boolean acceptsWhip() { return true; }
	public boolean acceptsYagi() { return !whipOnly; }
}

package dev.groundwave.mount;

/**
 * Server-tick authoritative smooth motion for yaw/pitch/height. Previous and
 * current values are kept so the client BER can interpolate between ticks.
 */
public final class MountSlewer {
	public static final float YAW_RATE_DEG_PER_TICK = 3.0f;
	public static final float PITCH_RATE_DEG_PER_TICK = 2.0f;
	public static final float HEIGHT_RATE_M_PER_TICK = 0.05f;
	private final MountKind kind;
	private float yaw, pitch, height;
	private float prevYaw, prevPitch, prevHeight;
	private float targetYaw, targetPitch, targetHeight;

	public MountSlewer(MountKind kind) {
		this.kind = kind;
	}

	public MountKind kind() { return kind; }
	public float yaw() { return yaw; }
	public float pitch() { return pitch; }
	public float heightMeters() { return height; }
	public float previousYaw() { return prevYaw; }
	public float previousPitch() { return prevPitch; }
	public float previousHeightMeters() { return prevHeight; }
	public float targetYaw() { return targetYaw; }
	public float targetPitch() { return targetPitch; }
	public float targetHeightMeters() { return targetHeight; }

	public void setTarget(float yaw, float pitch, float heightMeters) {
		// Normalize yaw to the nearest equivalent angle in (-180,180]. This is
		// the 180-degree correction for tracking and remote coordinate aims.
		this.targetYaw = kind.clampYaw(wrap(yaw));
		this.targetPitch = kind.clampPitch(pitch);
		this.targetHeight = kind.clampHeight(heightMeters);
	}

	public void snap(float yaw, float pitch, float heightMeters) {
		this.yaw = this.prevYaw = this.targetYaw = kind.clampYaw(yaw);
		this.pitch = this.prevPitch = this.targetPitch = kind.clampPitch(pitch);
		this.height = this.prevHeight = this.targetHeight = kind.clampHeight(heightMeters);
	}

	public void tick() {
		prevYaw = yaw; prevPitch = pitch; prevHeight = height;
		yaw = stepAngle(yaw, targetYaw, YAW_RATE_DEG_PER_TICK);
		pitch = stepAngle(pitch, targetPitch, PITCH_RATE_DEG_PER_TICK);
		float dh = targetHeight - height;
		height += Math.clamp(dh, -HEIGHT_RATE_M_PER_TICK, HEIGHT_RATE_M_PER_TICK);
	}

	private static float stepAngle(float current, float target, float maxStep) {
		float delta = wrap(target - current);
		return current + Math.clamp(delta, -maxStep, maxStep);
	}

	/** Signed shortest delta in degrees (-180, 180]. */
	public static float wrap(float delta) {
		delta = delta % 360.0f;
		if (delta > 180.0f) delta -= 360.0f;
		if (delta <= -180.0f) delta += 360.0f;
		return delta;
	}
}

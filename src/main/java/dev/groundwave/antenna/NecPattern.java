package dev.groundwave.antenna;

/**
 * A far-field gain pattern produced by NEC-2. Gains are stored on a regular
 * grid: azimuth 0..355 degrees in 5-degree steps and elevation -90..+90
 * degrees in uniform steps. The fixed catalog patterns use 5-degree elevation
 * steps; height-dependent mounted patterns use 1-degree steps to resolve the
 * ground-reflection lobes near the horizon. Azimuth follows compass bearings
 * (0 = north, 90 = east), so the same grid is used by ground-mounted and
 * rotator-mounted antennas.
 */
public final class NecPattern {
	public static final double AZIMUTH_STEP_DEG = 5.0;
	public static final double ELEVATION_STEP_DEG = 5.0;
	public static final int AZIMUTH_COUNT = 72;
	public static final int ELEVATION_COUNT = 37;
	public static final double MIN_ELEVATION_DEG = -90.0;
	public static final double MAX_ELEVATION_DEG = 90.0;
	private static final double FLOOR_DBI = -120.0;

	private final float[] gainDbi;
	private final double maxGainDbi;
	private final int elevationCount;
	private final double elevationStepDeg;

	/**
	 * @param gainsDbi row-major elevation grid: elevation index * AZIMUTH_COUNT
	 *                 + azimuth index. Values are in dBi.
	 */
	public NecPattern(float[] gainsDbi) {
		this(gainsDbi, ELEVATION_COUNT);
	}

	/**
	 * @param gainsDbi       row-major elevation grid
	 * @param elevationCount number of uniform elevation rows from -90 to +90
	 */
	public NecPattern(float[] gainsDbi, int elevationCount) {
		if (elevationCount < 2) {
			throw new IllegalArgumentException("NEC pattern needs at least two elevation rows");
		}
		if (gainsDbi == null || gainsDbi.length != AZIMUTH_COUNT * elevationCount) {
			throw new IllegalArgumentException("NEC pattern must have " + elevationCount + " x 72 samples");
		}
		this.gainDbi = gainsDbi.clone();
		this.elevationCount = elevationCount;
		this.elevationStepDeg = 180.0 / (elevationCount - 1);
		double max = FLOOR_DBI;
		for (float value : this.gainDbi) {
			if (!Float.isFinite(value)) throw new IllegalArgumentException("non-finite NEC pattern sample");
			max = Math.max(max, value);
		}
		this.maxGainDbi = max;
	}

	public double maxGainDbi() {
		return maxGainDbi;
	}

	public int elevationCount() { return elevationCount; }
	public double elevationStepDeg() { return elevationStepDeg; }

	/** Gain at the exact grid sample, useful for tests and diagnostics. */
	public double gainAtSample(int azimuthIndex, int elevationIndex) {
		int az = Math.floorMod(azimuthIndex, AZIMUTH_COUNT);
		int el = Math.clamp(elevationIndex, 0, elevationCount - 1);
		return gainDbi[el * AZIMUTH_COUNT + az];
	}

	/**
	 * Bilinearly interpolated far-field gain. Azimuth wraps around; elevation is
	 * clamped to the modeled hemisphere.
	 *
	 * @param azimuthDeg compass bearing inside the antenna's local frame (0 = north)
	 * @param elevationDeg elevation above the local horizon, +90 = zenith
	 */
	public double gainDbi(double azimuthDeg, double elevationDeg) {
		if (!Double.isFinite(azimuthDeg) || !Double.isFinite(elevationDeg)) return FLOOR_DBI;
		double az = ((azimuthDeg % 360.0) + 360.0) % 360.0 / AZIMUTH_STEP_DEG;
		int az0 = (int)Math.floor(az);
		double azFraction = az - az0;
		int az1 = (az0 + 1) % AZIMUTH_COUNT;
		az0 %= AZIMUTH_COUNT;

		double elClamped = Math.clamp(elevationDeg, MIN_ELEVATION_DEG, MAX_ELEVATION_DEG);
		double el = (elClamped - MIN_ELEVATION_DEG) / elevationStepDeg;
		int el0 = (int)Math.floor(el);
		double elFraction = el - el0;
		int el1 = Math.min(elevationCount - 1, el0 + 1);
		el0 = Math.min(elevationCount - 1, el0);

		double g00 = gainDbi[el0 * AZIMUTH_COUNT + az0];
		double g01 = gainDbi[el0 * AZIMUTH_COUNT + az1];
		double g10 = gainDbi[el1 * AZIMUTH_COUNT + az0];
		double g11 = gainDbi[el1 * AZIMUTH_COUNT + az1];
		double lower = g00 + (g01 - g00) * azFraction;
		double upper = g10 + (g11 - g10) * azFraction;
		return lower + (upper - lower) * elFraction;
	}

	/** Gain toward a local vector where +X is east, +Y is up and -Z is north. */
	public double gainDbiToward(double dx, double dy, double dz) {
		double horizontal = Math.hypot(dx, dz);
		if (horizontal < 1.0e-9) {
			if (Math.abs(dy) < 1.0e-9) return maxGainDbi;
			return gainDbi(0.0, dy >= 0.0 ? 90.0 : -90.0);
		}
		double azimuth = Math.toDegrees(Math.atan2(dx, -dz));
		double elevation = Math.toDegrees(Math.atan2(dy, horizontal));
		return gainDbi(azimuth, elevation);
	}
}

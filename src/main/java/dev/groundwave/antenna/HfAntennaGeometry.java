package dev.groundwave.antenna;

/**
 * HF antenna catalog backed by NEC-2 results over average ground. Mounted
 * dipoles (DP/FD) use height-dependent 3D patterns; direct-ground antennas use
 * their installed-height patterns. SWR tables cover the simulated amateur
 * bands. A-FD-3B is the true two-terminal common-feed fan including mutual
 * coupling and 28.5 MHz parallel-RLC traps. A-EF-100 includes measured 49:1
 * unun insertion loss (0.06–0.25 dB) instead of an ideal transformer.
 */
public final class HfAntennaGeometry {
	public enum Model { DP070, IV070, FD3B, EF100, LV070, GP070 }
	public static final double DEFAULT_MOUNTED_HEIGHT_M = 10.0;
	private static final double[] HZ_40 = {7.0, 7.05, 7.1, 7.15, 7.2, 7.25, 7.3};
	private static final double[] HZ_20_FD = {14.0, 14.05, 14.1, 14.15, 14.2, 14.25, 14.3, 14.35};
	private static final double[] HZ_10_FD = {28.0, 28.1, 28.2, 28.3, 28.4, 28.5, 28.6, 28.7, 28.8, 28.9,
		29.0, 29.1, 29.2, 29.3, 29.4, 29.5, 29.6, 29.7};
	private static final double[] EF_HZ = {3.5, 3.6, 3.7, 3.8, 3.9, 4.0, 7.0, 7.05, 7.1, 7.15, 7.2, 7.25, 7.3,
		10.1, 10.15, 14.0, 14.05, 14.1, 14.15, 14.2, 14.25, 14.3, 14.35, 18.068, 18.118, 18.168,
		21.0, 21.05, 21.1, 21.15, 21.2, 21.25, 21.3, 21.35, 21.4, 21.45, 24.89, 24.915, 24.94, 24.965, 24.99,
		28.0, 28.1, 28.2, 28.3, 28.4, 28.5, 28.6, 28.7, 28.8, 28.9, 29.0, 29.1, 29.2, 29.3, 29.4, 29.5, 29.6, 29.7};
	private static final double[] EF_SWR = {97.89, 93.17, 88.69, 84.39, 80.25, 76.25,
		1.20, 1.38, 1.62, 1.89, 2.20, 2.55, 2.94, 27.71, 27.68,
		2.94, 2.72, 2.53, 2.35, 2.20, 2.07, 1.97, 1.90, 15.68, 15.65, 15.61,
		5.26, 5.01, 4.77, 4.54, 4.31, 4.09, 3.88, 3.67, 3.48, 3.29,
		11.43, 11.46, 11.50, 11.52, 11.55,
		6.90, 6.51, 6.11, 5.70, 5.30, 4.89, 4.49, 4.09, 3.71, 3.35, 3.02, 2.72, 2.46, 2.25, 2.10, 2.02, 2.02, 2.10};

	private static final double[] DP_SWR = {1.59, 1.57, 1.62, 1.73, 1.88, 2.07, 2.29};
	private static final double[] IV_SWR = {1.15, 1.19, 1.37, 1.60, 1.86, 2.16, 2.49};
	private static final double[] LV_SWR = {5.79, 5.46, 5.75, 6.65, 8.14, 10.17, 12.74};
	private static final double[] GP_SWR = {1.103, 1.056, 1.138, 1.249, 1.373, 1.506, 1.649};
	/** Supported A-IV-070 droop angles below horizontal (apex 6.50 m, arms 10.0 m). */
	public static final int[] IV_ANGLES_DEG = {20, 22, 24, 26, 28, 30, 32, 34, 36, 38};
	private static final double[][] IV_SWR_BY_ANGLE = {
		{1.45, 1.24, 1.15, 1.26, 1.45, 1.69, 1.96}, // 20 deg
		{1.44, 1.23, 1.14, 1.26, 1.45, 1.69, 1.96}, // 22 deg
		{1.43, 1.22, 1.14, 1.26, 1.46, 1.70, 1.98}, // 24 deg
		{1.41, 1.21, 1.14, 1.27, 1.48, 1.72, 2.00}, // 26 deg
		{1.38, 1.19, 1.14, 1.29, 1.50, 1.75, 2.03}, // 28 deg
		{1.34, 1.16, 1.16, 1.32, 1.54, 1.80, 2.09}, // 30 deg
		{1.29, 1.14, 1.19, 1.38, 1.61, 1.87, 2.17}, // 32 deg
		{1.22, 1.13, 1.26, 1.46, 1.71, 1.98, 2.29}, // 34 deg
		{1.15, 1.19, 1.37, 1.60, 1.86, 2.16, 2.49}, // 36 deg (default)
		{1.19, 1.37, 1.59, 1.86, 2.15, 2.48, 2.84}, // 38 deg
	};
	private static final double[] FD40_SWR = {1.40, 1.25, 1.14, 1.10, 1.18, 1.30, 1.43};
	private static final double[] FD20_SWR = {2.25, 2.14, 2.08, 2.06, 2.07, 2.11, 2.17, 2.26};
	private static final double[] FD10_SWR = {1.52, 1.36, 1.24, 1.20, 1.25, 1.34, 1.46, 1.59, 1.74, 1.88,
		2.04, 2.19, 2.33, 2.43, 2.43, 2.22, 1.85, 1.70};

	private final Model model;
	private HfAntennaGeometry(Model model) { this.model = model; }
	public static final HfAntennaGeometry FULL_DIPOLE_070 = new HfAntennaGeometry(Model.DP070);
	public static final HfAntennaGeometry INVERTED_V_070 = new HfAntennaGeometry(Model.IV070);
	public static final HfAntennaGeometry FAN_3B = new HfAntennaGeometry(Model.FD3B);
	public static final HfAntennaGeometry END_FED_100 = new HfAntennaGeometry(Model.EF100);
	public static final HfAntennaGeometry LOADED_VERTICAL_070 = new HfAntennaGeometry(Model.LV070);
	public static final HfAntennaGeometry GROUND_PLANE_070 = new HfAntennaGeometry(Model.GP070);
	public Model model() { return model; }

	public Polarization polarization() {
		return switch (model) {
			case DP070, IV070, FD3B, EF100 -> Polarization.HORIZONTAL;
			case LV070, GP070 -> Polarization.VERTICAL;
		};
	}

	public double swr50(double frequencyHz) {
		double mhz = frequencyHz / 1.0e6;
		return switch (model) {
			case DP070 -> inBand(mhz, 7.0, 7.3) ? NecTables.interpolate(mhz, HZ_40, DP_SWR) : 99.0;
			case IV070 -> inBand(mhz, 7.0, 7.3) ? NecTables.interpolate(mhz, HZ_40, IV_SWR) : 99.0;
			case LV070 -> inBand(mhz, 7.0, 7.3) ? NecTables.interpolate(mhz, HZ_40, LV_SWR) : 99.0;
			case GP070 -> inBand(mhz, 7.0, 7.3) ? NecTables.interpolate(mhz, HZ_40, GP_SWR) : 99.0;
			case FD3B -> {
				if (inBand(mhz, 7.0, 7.3)) yield NecTables.interpolate(mhz, HZ_40, FD40_SWR);
				if (inBand(mhz, 14.0, 14.35)) yield NecTables.interpolate(mhz, HZ_20_FD, FD20_SWR);
				if (inBand(mhz, 28.0, 29.7)) yield NecTables.interpolate(mhz, HZ_10_FD, FD10_SWR);
				yield 99.0;
			}
			case EF100 -> inEfBand(mhz) ? NecTables.interpolate(mhz, EF_HZ, EF_SWR) : 99.0;
		};
	}

	/** SWR of the adjustable inverted-V at its configured droop angle (other models ignore the angle). */
	public double swr50(double frequencyHz, double ivAngleDeg) {
		double mhz = frequencyHz / 1.0e6;
		if (model == Model.IV070) {
			if (!inBand(mhz, 7.0, 7.3)) return 99.0;
			return NecTables.interpolate(mhz, HZ_40, IV_SWR_BY_ANGLE[ivAngleIndex(ivAngleDeg)]);
		}
		return swr50(frequencyHz);
	}

	/** Nearest supported A-IV-070 droop angle in degrees. */
	public static int nearestIvAngleDeg(double angleDeg) {
		return IV_ANGLES_DEG[ivAngleIndex(angleDeg)];
	}

	private static int ivAngleIndex(double angleDeg) {
		double a = Double.isFinite(angleDeg) ? angleDeg : 36.0;
		int idx = (int)Math.round((a - IV_ANGLES_DEG[0]) / 2.0);
		return Math.clamp(idx, 0, IV_ANGLES_DEG.length - 1);
	}

	public double maxGainDbi(double frequencyHz) {
		return maxGainDbi(frequencyHz, DEFAULT_MOUNTED_HEIGHT_M);
	}

	public double maxGainDbi(double frequencyHz, double heightMeters) {
		String base = heightPatternBase(frequencyHz);
		if (base != null) return NecHeightPatterns.maxGainDbi(base, heightMeters);
		return patternFor(frequencyHz).maxGainDbi();
	}

	/** Gain toward a local vector: +X east, +Y up, -Z north. */
	public double gainDbiToward(double frequencyHz, double dx, double dy, double dz) {
		return gainDbiToward(frequencyHz, dx, dy, dz, DEFAULT_MOUNTED_HEIGHT_M);
	}

	public double gainDbiToward(double frequencyHz, double dx, double dy, double dz, double heightMeters) {
		String base = heightPatternBase(frequencyHz);
		if (base == null) return patternFor(frequencyHz).gainDbiToward(dx, dy, dz);
		double horizontal = Math.hypot(dx, dz);
		if (horizontal < 1.0e-9 && Math.abs(dy) < 1.0e-9) return NecHeightPatterns.maxGainDbi(base, heightMeters);
		double az = horizontal < 1.0e-9 ? 0.0 : Math.toDegrees(Math.atan2(dx, -dz));
		double el = horizontal < 1.0e-9 ? (dy >= 0.0 ? 90.0 : -90.0) : Math.toDegrees(Math.atan2(dy, horizontal));
		return NecHeightPatterns.gainDbi(base, heightMeters, az, el);
	}

	/** Directional gain for an angle-adjustable inverted-V (uses the NEC pattern simulated at that angle). */
	public double ivGainDbiToward(double frequencyHz, double dx, double dy, double dz, double ivAngleDeg) {
		if (model == Model.IV070) {
			String id = "HF_IV_070@A" + IV_ANGLES_DEG[ivAngleIndex(ivAngleDeg)];
			return NecPatternLibrary.require(id).gainDbiToward(dx, dy, dz);
		}
		return gainDbiToward(frequencyHz, dx, dy, dz);
	}

	public double maxGainDbiForIvAngle(double ivAngleDeg) {
		String id = "HF_IV_070@A" + IV_ANGLES_DEG[ivAngleIndex(ivAngleDeg)];
		return NecPatternLibrary.require(id).maxGainDbi();
	}

	/** Base pattern ID for antennas whose gain depends on mounting height. */
	public String heightPatternBase(double frequencyHz) {
		double mhz = frequencyHz / 1.0e6;
		return switch (model) {
			case DP070 -> "HF_DP_070";
			case FD3B -> mhz >= 27.0 ? "HF_FD_3B@28.5" : mhz >= 13.0 ? "HF_FD_3B@14.2" : "HF_FD_3B@7.05";
			default -> null;
		};
	}

	private NecPattern patternFor(double frequencyHz) {
		double mhz = frequencyHz / 1.0e6;
		String id = switch (model) {
			case DP070 -> "HF_DP_070"; // height-dependent; never used for gain
			case IV070 -> "HF_IV_070";
			case LV070 -> "HF_LV_070";
			case GP070 -> "HF_GP_070";
			case FD3B -> "HF_FD_3B@7.05"; // height-dependent; never used for gain
			case EF100 -> efPatternId(mhz);
		};
		return NecPatternLibrary.require(id);
	}

	private static String efPatternId(double mhz) {
		if (mhz < 5.5) return "HF_EF_100@3.8";
		if (mhz < 8.5) return "HF_EF_100@7.05";
		if (mhz < 12.0) return "HF_EF_100@10.1";
		if (mhz < 16.0) return "HF_EF_100@14.1";
		if (mhz < 19.5) return "HF_EF_100@18.1";
		if (mhz < 23.0) return "HF_EF_100@21.1";
		if (mhz < 26.5) return "HF_EF_100@24.9";
		return "HF_EF_100@28.5";
	}

	private static boolean inEfBand(double mhz) {
		return inBand(mhz, 3.5, 4.0) || inBand(mhz, 7.0, 7.3) || inBand(mhz, 10.1, 10.15)
			|| inBand(mhz, 14.0, 14.35) || inBand(mhz, 18.068, 18.168) || inBand(mhz, 21.0, 21.45)
			|| inBand(mhz, 24.89, 24.99) || inBand(mhz, 28.0, 29.7);
	}

	private static boolean inBand(double value, double low, double high) {
		return value >= low && value <= high;
	}
}

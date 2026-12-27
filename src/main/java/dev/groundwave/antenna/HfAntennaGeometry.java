package dev.groundwave.antenna;

/**
 * HF antenna catalog backed entirely by NEC-2 results over average ground
 * (epsr = 13, sigma = 0.005 S/m). SWR tables cover the amateur bands the
 * antennas were simulated on; full 3D gain patterns are loaded from the
 * bundled NEC pattern pack.
 */
public final class HfAntennaGeometry {
	public enum Model { DP070, IV070, FD3B, EF100, LV070, GP070 }
	private static final double[] HZ_40 = {7.0, 7.05, 7.1, 7.15, 7.2, 7.25, 7.3};
	private static final double[] HZ_20_FD = {14.0, 14.05, 14.1, 14.15, 14.2, 14.25, 14.3, 14.35};
	private static final double[] HZ_10_FD = {28.0, 28.1, 28.2, 28.3, 28.4, 28.5, 28.6, 28.7, 28.8, 28.9,
		29.0, 29.1, 29.2, 29.3, 29.4, 29.5, 29.6, 29.7};
	private static final double[] EF_HZ = {3.5, 3.6, 3.7, 3.8, 3.9, 4.0, 7.0, 7.05, 7.1, 7.15, 7.2, 7.25, 7.3,
		10.1, 10.15, 14.0, 14.05, 14.1, 14.15, 14.2, 14.25, 14.3, 14.35, 18.068, 18.118, 18.168,
		21.0, 21.05, 21.1, 21.15, 21.2, 21.25, 21.3, 21.35, 21.4, 21.45, 24.89, 24.915, 24.94, 24.965, 24.99,
		28.0, 28.1, 28.2, 28.3, 28.4, 28.5, 28.6, 28.7, 28.8, 28.9, 29.0, 29.1, 29.2, 29.3, 29.4, 29.5, 29.6, 29.7};
	private static final double[] EF_SWR = {416.21, 373.06, 334.48, 299.92, 268.91, 241.02,
		1.21, 1.38, 1.62, 1.90, 2.22, 2.59, 3.00, 63.05, 63.48,
		3.22, 2.97, 2.74, 2.54, 2.36, 2.21, 2.10, 2.01, 37.70, 37.71, 37.69,
		6.82, 6.42, 6.03, 5.67, 5.32, 4.99, 4.68, 4.38, 4.11, 3.85,
		27.24, 27.48, 27.71, 27.93, 28.15,
		11.43, 10.41, 9.43, 8.50, 7.62, 6.80, 6.04, 5.34, 4.71, 4.14, 3.64, 3.22, 2.86, 2.58, 2.39, 2.29, 2.29, 2.39};

	private static final double[] DP_SWR = {1.59, 1.57, 1.62, 1.73, 1.88, 2.07, 2.29};
	private static final double[] IV_SWR = {2.75, 3.12, 3.52, 3.95, 4.41, 4.90, 5.41};
	private static final double[] LV_SWR = {5.79, 5.46, 5.75, 6.65, 8.14, 10.17, 12.74};
	private static final double[] GP_SWR = {1.103, 1.056, 1.138, 1.249, 1.373, 1.506, 1.649};
	private static final double[] FD40_SWR = {1.10, 1.23, 1.37, 1.53, 1.69, 1.87, 2.06};
	private static final double[] FD20_SWR = {2.27, 2.15, 2.07, 2.02, 2.00, 2.01, 2.05, 2.10};
	private static final double[] FD10_SWR = {4.13, 3.17, 2.48, 2.02, 1.76, 1.68, 1.75, 1.91, 2.12, 2.36,
		2.62, 2.88, 3.13, 3.39, 3.63, 3.87, 4.11, 4.33};

	private final Model model;
	private HfAntennaGeometry(Model model) { this.model = model; }
	public static final HfAntennaGeometry FULL_DIPOLE_070 = new HfAntennaGeometry(Model.DP070);
	public static final HfAntennaGeometry INVERTED_V_070 = new HfAntennaGeometry(Model.IV070);
	public static final HfAntennaGeometry FAN_3B = new HfAntennaGeometry(Model.FD3B);
	public static final HfAntennaGeometry END_FED_100 = new HfAntennaGeometry(Model.EF100);
	public static final HfAntennaGeometry LOADED_VERTICAL_070 = new HfAntennaGeometry(Model.LV070);
	public static final HfAntennaGeometry GROUND_PLANE_070 = new HfAntennaGeometry(Model.GP070);
	public Model model() { return model; }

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

	public double maxGainDbi(double frequencyHz) {
		return patternFor(frequencyHz).maxGainDbi();
	}

	/** Gain toward a local vector: +X east, +Y up, -Z north. */
	public double gainDbiToward(double frequencyHz, double dx, double dy, double dz) {
		return patternFor(frequencyHz).gainDbiToward(dx, dy, dz);
	}

	private NecPattern patternFor(double frequencyHz) {
		double mhz = frequencyHz / 1.0e6;
		String id = switch (model) {
			case DP070 -> "HF_DP_070";
			case IV070 -> "HF_IV_070";
			case LV070 -> "HF_LV_070";
			case GP070 -> "HF_GP_070";
			case FD3B -> mhz >= 27.0 ? "HF_FD_3B@28.5" : mhz >= 13.0 ? "HF_FD_3B@14.2" : "HF_FD_3B@7.05";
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

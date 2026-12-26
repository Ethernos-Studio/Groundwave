package dev.groundwave.antenna;

/**
 * First-order HF antenna catalog. These are deliberately distinct radiating
 * systems, not a rescaled VHF whip: full-size dipoles, multi-resonant fan,
 * end-fed wire, inductively loaded short vertical and ground plane.
 */
public final class HfAntennaGeometry {
	public enum Model { DP070, IV070, FD3B, EF100, LV070, GP070 }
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
		double r; double q;
		switch (model) {
			case DP070 -> { r = 73.0; q = 28.0; }
			case IV070 -> { r = 52.0; q = 24.0; }
			case FD3B -> {
				double best = Double.POSITIVE_INFINITY;
				for (double f : new double[]{7_050_000.0, 14_200_000.0, 28_500_000.0}) best = Math.min(best, resonantSwr(frequencyHz, f, 52.0, 32.0));
				return best;
			}
			case EF100 -> { return 5.0 + 25.0 * Math.abs(frequencyHz / 14_000_000.0 - Math.round(frequencyHz / 14_000_000.0)); }
			case LV070 -> { r = 38.0; q = 180.0; }
			case GP070 -> { r = 36.0; q = 42.0; }
			default -> throw new IllegalStateException();
		}
		return resonantSwr(frequencyHz, 7_050_000.0, r, q);
	}

	private static double resonantSwr(double f, double f0, double r, double q) {
		double ratio = f / f0;
		double x = r * q * (ratio - 1.0 / ratio);
		double gamma = Math.hypot(r - 50.0, x) / Math.hypot(r + 50.0, x);
		return (1.0 + gamma) / Math.max(1.0e-9, 1.0 - gamma);
	}

	public double gainDbiToward(double frequencyHz, double dx, double dy, double dz) {
		double horizontal = Math.hypot(dx, dz);
		double distance = Math.sqrt(horizontal * horizontal + dy * dy);
		if (distance < 1.0e-9) return maxGainDbi(frequencyHz);
		double el = Math.atan2(Math.abs(dy), Math.max(1.0e-9, horizontal));
		return switch (model) {
			case DP070, FD3B -> 2.14 + 10.0 * Math.log10(Math.max(0.05, Math.pow(Math.cos(Math.PI / 2.0 * Math.cos(el)), 2) / Math.sin(el)));
			case IV070 -> 1.8 - 3.0 * Math.pow(el / (Math.PI / 2.0), 2);
			case EF100 -> 1.5 + 1.5 * Math.cos(el * 2.0);
			case LV070 -> -3.0;
			case GP070 -> 2.1 - 5.0 * Math.pow(el / (Math.PI / 2.0), 2);
			default -> 0.0;
		};
	}
	public double maxGainDbi(double frequencyHz) {
		return switch (model) { case DP070 -> 2.14; case IV070 -> 1.8; case FD3B -> 2.1; case EF100 -> 0.0; case LV070 -> -3.0; case GP070 -> 2.1; };
	}
}

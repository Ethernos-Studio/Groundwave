package dev.groundwave.antenna;

/**
 * Dual-band cross-polarised Yagi. VHF elements are horizontal and UHF elements
 * vertical on the same 1.5 m metal boom; the boom and the vertical support mast
 * are included in the NEC-2 model. SWR curves are free-space values of the full
 * structure (boom, mast, all elements). Gain uses height-dependent 3D patterns
 * over average ground, with a metal mast from ground to boom at each height.
 */
public final class YagiGeometry {
	public static final double DEFAULT_HEIGHT_M = 10.0;
	public final int vhfElements;
	public final int uhfElements;
	public final double boomLengthMeters;
	private final double[] vhfHz, vhfSwr, uhfHz, uhfSwr;
	private final String vhfPatternBase, uhfPatternBase;

	private YagiGeometry(int vhfElements, int uhfElements, double boomLengthMeters,
			double[] vhfHz, double[] vhfSwr, String vhfPatternBase,
			double[] uhfHz, double[] uhfSwr, String uhfPatternBase) {
		this.vhfElements = vhfElements;
		this.uhfElements = uhfElements;
		this.boomLengthMeters = boomLengthMeters;
		this.vhfHz = vhfHz;
		this.vhfSwr = vhfSwr;
		this.uhfHz = uhfHz;
		this.uhfSwr = uhfSwr;
		this.vhfPatternBase = vhfPatternBase;
		this.uhfPatternBase = uhfPatternBase;
	}

	private static final double[] VHF_HZ = {144.0, 144.5, 145.0, 145.5, 146.0, 146.5, 147.0, 147.5, 148.0};
	private static final double[] UHF_HZ = {430, 431, 432, 433, 434, 435, 436, 437, 438, 439, 440};

	public static YagiGeometry aYU4V7_15() {
		return new YagiGeometry(7, 4, 1.5,
			VHF_HZ, new double[]{1.690, 1.610, 1.560, 1.530, 1.530, 1.550, 1.600, 1.690, 1.810}, "YAGI_U4V7_15@145.5",
			UHF_HZ, new double[]{1.170, 1.160, 1.140, 1.120, 1.100, 1.090, 1.080, 1.090, 1.110, 1.140, 1.190}, "YAGI_U4V7_15@435");
	}

	public static YagiGeometry aYU5V3_15() {
		return new YagiGeometry(3, 5, 1.5,
			VHF_HZ, new double[]{1.810, 1.750, 1.710, 1.680, 1.670, 1.680, 1.710, 1.750, 1.820}, "YAGI_U5V3_15@145.5",
			UHF_HZ, new double[]{1.330, 1.260, 1.200, 1.130, 1.080, 1.040, 1.060, 1.120, 1.190, 1.250, 1.330}, "YAGI_U5V3_15@435");
	}

	public static YagiGeometry aYU7V4_15() {
		return new YagiGeometry(4, 7, 1.5,
			VHF_HZ, new double[]{1.790, 1.620, 1.480, 1.380, 1.320, 1.320, 1.390, 1.540, 1.780}, "YAGI_U7V4_15@145.5",
			UHF_HZ, new double[]{1.310, 1.250, 1.200, 1.150, 1.110, 1.100, 1.110, 1.150, 1.200, 1.250, 1.300}, "YAGI_U7V4_15@435");
	}

	public boolean supported(double frequencyHz) {
		return inBand(frequencyHz, 144_000_000.0, 148_000_000.0)
			|| inBand(frequencyHz, 430_000_000.0, 440_000_000.0);
	}

	public double swr50(double frequencyHz) {
		if (inBand(frequencyHz, 144_000_000.0, 148_000_000.0)) {
			return NecTables.interpolate(frequencyHz / 1.0e6, vhfHz, vhfSwr);
		}
		if (inBand(frequencyHz, 430_000_000.0, 440_000_000.0)) {
			return NecTables.interpolate(frequencyHz / 1.0e6, uhfHz, uhfSwr);
		}
		return 12.0;
	}

	public double maxGainDbi(double frequencyHz) {
		return maxGainDbi(frequencyHz, DEFAULT_HEIGHT_M);
	}

	public double maxGainDbi(double frequencyHz, double heightMeters) {
		if (inBand(frequencyHz, 144_000_000.0, 148_000_000.0)) {
			return NecHeightPatterns.maxGainDbi(vhfPatternBase, heightMeters);
		}
		if (inBand(frequencyHz, 430_000_000.0, 440_000_000.0)) {
			return NecHeightPatterns.maxGainDbi(uhfPatternBase, heightMeters);
		}
		return -120.0;
	}

	public double gainDbiToward(long frequencyHz, double dx, double dy, double dz, double forwardX, double forwardZ) {
		return gainDbiToward(frequencyHz, dx, dy, dz, forwardX, forwardZ, DEFAULT_HEIGHT_M);
	}

	/**
	 * NEC far-field gain toward a target. The horizontal forward vector selects
	 * the yaw of the Yagi; elevation is relative to the local horizon. Rotator
	 * pitch is already folded into the local target vector by the caller.
	 */
	public double gainDbiToward(long frequencyHz, double dx, double dy, double dz,
			double forwardX, double forwardZ, double heightMeters) {
		String base;
		if (inBand(frequencyHz, 144_000_000.0, 148_000_000.0)) base = vhfPatternBase;
		else if (inBand(frequencyHz, 430_000_000.0, 440_000_000.0)) base = uhfPatternBase;
		else return -120.0;

		double horizontal = Math.hypot(dx, dz);
		if (horizontal < 1.0e-9 && Math.abs(dy) < 1.0e-9) return NecHeightPatterns.maxGainDbi(base, heightMeters);
		double targetBearing = Math.toDegrees(Math.atan2(dx, -dz));
		double beamBearing = Math.toDegrees(Math.atan2(forwardX, -forwardZ));
		double relativeAzimuth = ((targetBearing - beamBearing + 540.0) % 360.0) - 180.0;
		double elevation = horizontal < 1.0e-9
			? (dy >= 0.0 ? 90.0 : -90.0)
			: Math.toDegrees(Math.atan2(dy, horizontal));
		return NecHeightPatterns.gainDbi(base, heightMeters, relativeAzimuth, elevation);
	}

	private static boolean inBand(double hz, double low, double high) {
		return hz >= low && hz <= high;
	}
}

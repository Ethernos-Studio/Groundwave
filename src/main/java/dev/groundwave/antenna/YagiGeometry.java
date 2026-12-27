package dev.groundwave.antenna;

/**
 * Dual-band cross-polarised Yagi. VHF elements are horizontal and UHF elements
 * vertical on the same 1.5 m boom. SWR curves and full three-dimensional gain
 * patterns come from NEC-2 runs of the complete interlaced structure, including
 * mutual coupling between every VHF/UHF element (free-space, thin-wire model).
 */
public final class YagiGeometry {
	public final int vhfElements;
	public final int uhfElements;
	public final double boomLengthMeters;
	private final double[] vhfHz, vhfSwr, uhfHz, uhfSwr;
	private final NecPattern vhfPattern, uhfPattern;
	private final double vhfMaxGainDbi, uhfMaxGainDbi;

	private YagiGeometry(int vhfElements, int uhfElements, double boomLengthMeters,
			double[] vhfHz, double[] vhfSwr, String vhfPatternId,
			double[] uhfHz, double[] uhfSwr, String uhfPatternId) {
		this.vhfElements = vhfElements;
		this.uhfElements = uhfElements;
		this.boomLengthMeters = boomLengthMeters;
		this.vhfHz = vhfHz;
		this.vhfSwr = vhfSwr;
		this.uhfHz = uhfHz;
		this.uhfSwr = uhfSwr;
		this.vhfPattern = NecPatternLibrary.require(vhfPatternId);
		this.uhfPattern = NecPatternLibrary.require(uhfPatternId);
		this.vhfMaxGainDbi = vhfPattern.maxGainDbi();
		this.uhfMaxGainDbi = uhfPattern.maxGainDbi();
	}

	private static final double[] VHF_HZ = {144.0, 144.5, 145.0, 145.5, 146.0, 146.5, 147.0, 147.5, 148.0};
	private static final double[] UHF_HZ = {430, 431, 432, 433, 434, 435, 436, 437, 438, 439, 440};

	public static YagiGeometry aYU4V7_15() {
		return new YagiGeometry(7, 4, 1.5,
			VHF_HZ, new double[]{1.690, 1.612, 1.558, 1.528, 1.524, 1.548, 1.601, 1.687, 1.810}, "YAGI_U4V7_15@145.5",
			UHF_HZ, new double[]{1.491, 1.483, 1.477, 1.476, 1.482, 1.497, 1.525, 1.569, 1.631, 1.713, 1.816}, "YAGI_U4V7_15@435");
	}

	public static YagiGeometry aYU5V3_15() {
		return new YagiGeometry(3, 5, 1.5,
			VHF_HZ, new double[]{1.807, 1.750, 1.707, 1.679, 1.668, 1.676, 1.702, 1.748, 1.815}, "YAGI_U5V3_15@145.5",
			UHF_HZ, new double[]{1.786, 1.718, 1.649, 1.578, 1.506, 1.432, 1.357, 1.283, 1.210, 1.141, 1.087}, "YAGI_U5V3_15@435");
	}

	public static YagiGeometry aYU7V4_15() {
		return new YagiGeometry(4, 7, 1.5,
			VHF_HZ, new double[]{1.791, 1.621, 1.482, 1.378, 1.318, 1.317, 1.388, 1.535, 1.775}, "YAGI_U7V4_15@145.5",
			UHF_HZ, new double[]{1.126, 1.112, 1.111, 1.131, 1.173, 1.234, 1.312, 1.408, 1.523, 1.659, 1.818}, "YAGI_U7V4_15@435");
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
		if (inBand(frequencyHz, 144_000_000.0, 148_000_000.0)) return vhfMaxGainDbi;
		if (inBand(frequencyHz, 430_000_000.0, 440_000_000.0)) return uhfMaxGainDbi;
		return -120.0;
	}

	/**
	 * NEC far-field gain toward a target. The horizontal forward vector selects
	 * the yaw of the Yagi; elevation is relative to the local horizon. Rotator
	 * pitch is already folded into the local target vector by the caller.
	 */
	public double gainDbiToward(long frequencyHz, double dx, double dy, double dz, double forwardX, double forwardZ) {
		NecPattern pattern;
		if (inBand(frequencyHz, 144_000_000.0, 148_000_000.0)) pattern = vhfPattern;
		else if (inBand(frequencyHz, 430_000_000.0, 440_000_000.0)) pattern = uhfPattern;
		else return -120.0;

		double horizontal = Math.hypot(dx, dz);
		if (horizontal < 1.0e-9 && Math.abs(dy) < 1.0e-9) return pattern.maxGainDbi();
		if (horizontal < 1.0e-9) return pattern.gainDbi(0.0, dy >= 0.0 ? 90.0 : -90.0);
		double targetBearing = Math.toDegrees(Math.atan2(dx, -dz));
		double beamBearing = Math.toDegrees(Math.atan2(forwardX, -forwardZ));
		double relativeAzimuth = ((targetBearing - beamBearing + 540.0) % 360.0) - 180.0;
		double elevation = Math.toDegrees(Math.atan2(dy, horizontal));
		return pattern.gainDbi(relativeAzimuth, elevation);
	}

	private static boolean inBand(double hz, double low, double high) {
		return hz >= low && hz <= high;
	}
}

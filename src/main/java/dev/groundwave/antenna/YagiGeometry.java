package dev.groundwave.antenna;

/**
 * Approximate fixed dual-band Yagi: VHF 7-element and UHF 4-element on a
 * 1.5 m boom. First-order model: band-specific maximum gain, Gaussian main
 * lobe, finite front-to-back ratio and band-specific 50 ohm SWR.
 */
public final class YagiGeometry {
	public final int vhfElements;
	public final int uhfElements;
	public final double boomLengthMeters;
	private final double vhfGainDbi, uhfGainDbi;
	private final double vhfAzBeamDeg, uhfAzBeamDeg;
	private final double fbRatioDb = 18.0;
	private final double vhfCentreHz = 145_500_000.0, uhfCentreHz = 435_000_000.0;

	public YagiGeometry(int vhfElements, int uhfElements, double boomLengthMeters,
			double vhfGainDbi, double uhfGainDbi, double vhfAzBeamDeg, double uhfAzBeamDeg) {
		this.vhfElements = vhfElements;
		this.uhfElements = uhfElements;
		this.boomLengthMeters = boomLengthMeters;
		this.vhfGainDbi = vhfGainDbi;
		this.uhfGainDbi = uhfGainDbi;
		this.vhfAzBeamDeg = vhfAzBeamDeg;
		this.uhfAzBeamDeg = uhfAzBeamDeg;
	}

	public static YagiGeometry aYU4V7_15() {
		return new YagiGeometry(7, 4, 1.5, 10.5, 7.5, 58.0, 76.0);
	}

	public static YagiGeometry aYU5V3_15() {
		return new YagiGeometry(3, 5, 1.5, 6.5, 8.5, 80.0, 55.0);
	}

	public static YagiGeometry aYU7V4_15() {
		return new YagiGeometry(4, 7, 1.5, 7.5, 11.0, 70.0, 48.0);
	}

	public boolean supported(double frequencyHz) {
		return inBand(frequencyHz, 144_000_000.0, 148_000_000.0)
			|| inBand(frequencyHz, 430_000_000.0, 440_000_000.0);
	}

	public double swr50(double frequencyHz) {
		double centre;
		double q;
		if (inBand(frequencyHz, 144_000_000.0, 148_000_000.0)) { centre = vhfCentreHz; q = 9.0; }
		else if (inBand(frequencyHz, 430_000_000.0, 440_000_000.0)) { centre = uhfCentreHz; q = 11.0; }
		else return 12.0;
		double ratio = frequencyHz / centre;
		double x = 50.0 * q * (ratio - 1.0 / ratio);
		double gamma = Math.abs(x) / Math.hypot(50.0, x);
		return (1.0 + gamma) / Math.max(1.0e-9, 1.0 - gamma);
	}

	/**
	 * @param forwardX,forwardZ horizontal unit vector of the Yagi main lobe
	 */
	public double gainDbiToward(long frequencyHz, double dx, double dy, double dz, double forwardX, double forwardZ) {
		double maxGain, azBeam;
		if (inBand(frequencyHz, 144_000_000.0, 148_000_000.0)) { maxGain = vhfGainDbi; azBeam = vhfAzBeamDeg; }
		else if (inBand(frequencyHz, 430_000_000.0, 440_000_000.0)) { maxGain = uhfGainDbi; azBeam = uhfAzBeamDeg; }
		else return -120.0;
		double horizontal = Math.hypot(dx, dz);
		double distance = Math.sqrt(horizontal * horizontal + dy * dy);
		if (distance < 1.0e-9) return maxGain;
		double forward = horizontal > 1.0e-9 ? (dx * forwardX + dz * forwardZ) / horizontal : 1.0;
		forward = Math.clamp(forward, -1.0, 1.0);
		double az = Math.acos(forward);
		double el = Math.atan2(Math.abs(dy), Math.max(horizontal, 1.0e-9));
		double azPower = Math.exp(-4.0 * Math.log(2.0) * Math.pow(az / Math.toRadians(azBeam), 2.0));
		double elPower = Math.exp(-4.0 * Math.log(2.0) * Math.pow(el / Math.toRadians(70.0), 2.0));
		double power = azPower * elPower;
		if (forward < 0.0) power = Math.min(power, Math.pow(10.0, -fbRatioDb / 10.0));
		return Math.max(-120.0, maxGain + 10.0 * Math.log10(Math.max(power, 1.0e-12)));
	}

	private static boolean inBand(double hz, double low, double high) {
		return hz >= low && hz <= high;
	}
}

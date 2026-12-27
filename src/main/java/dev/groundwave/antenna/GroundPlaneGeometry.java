package dev.groundwave.antenna;

/**
 * VHF ground-plane antenna backed by NEC-2 simulations over average ground
 * (epsr = 13, sigma = 0.005 S/m). A-GP-144 is a quarter-wave vertical with four
 * drooping radials; A-GP-185 is a 5/8-wave vertical with five drooping radials
 * and a Q=100 base matching coil. The 3D gain pattern is the NEC far field of
 * the full vertical + radial structure.
 */
public final class GroundPlaneGeometry {
	public static final double SPEED_OF_LIGHT = 299_792_458.0;
	private static final double[] BAND_HZ = {144.0, 144.5, 145.0, 145.5, 146.0, 146.5, 147.0, 147.5, 148.0};

	private final double designFrequencyHz;
	private final double elementLengthMeters;
	private final double radialLengthMeters;
	private final double radialDroopDeg;
	private final double resistanceOhms;
	private final double qFactor;
	private final int radialCount;
	private final double matchingInductanceMicroHenries;
	private final double matchingCoilQ;
	private final double[] swr;
	private final NecPattern pattern;

	private GroundPlaneGeometry(double designFrequencyHz, double elementLengthMeters,
			double radialLengthMeters, double radialDroopDeg, int radialCount,
			double resistanceOhms, double qFactor, double matchingInductanceMicroHenries,
			double matchingCoilQ, double[] swr, String patternId) {
		this.designFrequencyHz = designFrequencyHz;
		this.elementLengthMeters = elementLengthMeters;
		this.radialLengthMeters = radialLengthMeters;
		this.radialDroopDeg = radialDroopDeg;
		this.radialCount = radialCount;
		this.resistanceOhms = resistanceOhms;
		this.qFactor = qFactor;
		this.matchingInductanceMicroHenries = matchingInductanceMicroHenries;
		this.matchingCoilQ = matchingCoilQ;
		this.swr = swr;
		this.pattern = NecPatternLibrary.require(patternId);
	}

	public static final GroundPlaneGeometry AGP_144 = new GroundPlaneGeometry(
		145_500_000.0, 0.5152, 0.5625, 45.0, 4, 62.26, 14.0, 0.0, 0.0,
		new double[]{1.892, 1.921, 1.950, 1.978, 2.007, 2.036, 2.065, 2.095, 2.124}, "AGP_144");

	public static final GroundPlaneGeometry AGP_185 = new GroundPlaneGeometry(
		145_500_000.0, 1.2879, 0.6375, 45.0, 5, 59.29, 7.0, 93.65, 100.0,
		new double[]{1.296, 1.240, 1.201, 1.186, 1.199, 1.235, 1.288, 1.352, 1.424}, "AGP_185");

	public double designFrequencyHz() { return designFrequencyHz; }
	public double elementLengthMeters() { return elementLengthMeters; }
	public double radialLengthMeters() { return radialLengthMeters; }
	public double radialDroopDeg() { return radialDroopDeg; }
	public double resistanceOhms() { return resistanceOhms; }
	public double qFactor() { return qFactor; }
	public int radialCount() { return radialCount; }
	public double matchingInductanceMicroHenries() { return matchingInductanceMicroHenries; }
	public double matchingCoilQ() { return matchingCoilQ; }

	public double swr50(double frequencyHz) {
		if (frequencyHz < 144_000_000.0 || frequencyHz > 148_000_000.0) return 25.0;
		return NecTables.interpolate(frequencyHz / 1.0e6, BAND_HZ, swr);
	}

	public double gainDbi() {
		return pattern.maxGainDbi();
	}

	public double maxGainDbi() {
		return pattern.maxGainDbi();
	}

	/** Gain toward a local vector: +X east, +Y up, -Z north. */
	public double gainDbiToward(double dx, double dy, double dz) {
		return pattern.gainDbiToward(dx, dy, dz);
	}
}

package dev.groundwave.antenna;

/**
 * 48.7 cm VHF whip antennas modeled with NEC-2.
 *
 * <p>A-I-0487 is the 2 m mobile/base whip: a 48.7 cm quarter-wave rod over a
 * four-radial 0.6 m mount/vehicle counterpoise on average ground. A-B-0487 is
 * the handheld rubber duck: the same rod against a 0.25 m radio-body
 * counterpoise with 10 ohm body loss, and a Q=100 293 nH base matching coil.
 * The handheld model is free-space; the mobile whip is over average ground.</p>
 */
public final class WhipGeometry {
	private static final double[] BAND_HZ = {144.0, 144.5, 145.0, 145.5, 146.0, 146.5, 147.0, 147.5, 148.0};

	private final double elementLengthMeters;
	private final double feedHeightMeters;
	private final double radialLengthMeters;
	private final int radialCount;
	private final double bodyCounterpoiseMeters;
	private final double bodyLossOhms;
	private final double matchingInductanceMicroHenries;
	private final double matchingCoilQ;
	private final double[] swr;
	private final NecPattern pattern;

	private WhipGeometry(double elementLengthMeters, double feedHeightMeters,
			double radialLengthMeters, int radialCount, double bodyCounterpoiseMeters,
			double bodyLossOhms, double matchingInductanceMicroHenries, double matchingCoilQ,
			double[] swr, String patternId) {
		this.elementLengthMeters = elementLengthMeters;
		this.feedHeightMeters = feedHeightMeters;
		this.radialLengthMeters = radialLengthMeters;
		this.radialCount = radialCount;
		this.bodyCounterpoiseMeters = bodyCounterpoiseMeters;
		this.bodyLossOhms = bodyLossOhms;
		this.matchingInductanceMicroHenries = matchingInductanceMicroHenries;
		this.matchingCoilQ = matchingCoilQ;
		this.swr = swr;
		this.pattern = NecPatternLibrary.require(patternId);
	}

	public static final WhipGeometry A_I_0487 = new WhipGeometry(
		0.4862, 0.08125, 0.6, 4, 0.0, 0.0, 0.0, 0.0,
		new double[]{1.748, 1.714, 1.688, 1.670, 1.661, 1.659, 1.666, 1.681, 1.703}, "WHIP_0487");

	public static final WhipGeometry A_B_0487 = new WhipGeometry(
		0.4862, 0.0, 0.0, 0, 0.25, 10.0, 293.22, 100.0,
		new double[]{1.604, 1.576, 1.565, 1.569, 1.588, 1.621, 1.667, 1.724, 1.791}, "RUBBER_DUCK_0487");

	public double elementLengthMeters() { return elementLengthMeters; }
	public double feedHeightMeters() { return feedHeightMeters; }
	public double radialLengthMeters() { return radialLengthMeters; }
	public int radialCount() { return radialCount; }
	public double bodyCounterpoiseMeters() { return bodyCounterpoiseMeters; }
	public double bodyLossOhms() { return bodyLossOhms; }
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

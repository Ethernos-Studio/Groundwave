package dev.groundwave.antenna;

/**
 * Approximate ground-plane vertical: a series-resonant electrically-short
 * radiator with resistance R, Q and radial count metadata. This is a
 * first-order model (not a MoM solve) used to distinguish the A-GP family.
 */
public final class GroundPlaneGeometry {
	public static final double SPEED_OF_LIGHT = 299_792_458.0;
	private final double designFrequencyHz;
	private final double elementLengthMeters;
	private final double resistanceOhms;
	private final double qFactor;
	private final double gainDbi;
	private final int radialCount;

	public GroundPlaneGeometry(double designFrequencyHz, double elementLengthMeters,
			double resistanceOhms, double qFactor, double gainDbi, int radialCount) {
		if (!(designFrequencyHz > 0.0) || !(elementLengthMeters > 0.0) || !(resistanceOhms > 0.0)
			|| !(qFactor > 0.0) || radialCount < 0) throw new IllegalArgumentException("invalid ground plane");
		this.designFrequencyHz = designFrequencyHz;
		this.elementLengthMeters = elementLengthMeters;
		this.resistanceOhms = resistanceOhms;
		this.qFactor = qFactor;
		this.gainDbi = gainDbi;
		this.radialCount = radialCount;
	}

	public double designFrequencyHz() { return designFrequencyHz; }
	public double elementLengthMeters() { return elementLengthMeters; }
	public double resistanceOhms() { return resistanceOhms; }
	public double qFactor() { return qFactor; }
	public double gainDbi() { return gainDbi; }
	public int radialCount() { return radialCount; }

	public double reactanceOhms(double frequencyHz) {
		double ratio = frequencyHz / designFrequencyHz;
		return resistanceOhms * qFactor * (ratio - 1.0 / ratio);
	}

	public double swr50(double frequencyHz) {
		double x = reactanceOhms(frequencyHz);
		double rMinus = resistanceOhms - 50.0;
		double rPlus = resistanceOhms + 50.0;
		double gamma = Math.sqrt((rMinus * rMinus + x * x) / (rPlus * rPlus + x * x));
		return (1.0 + gamma) / Math.max(1.0e-12, 1.0 - gamma);
	}

	/**
	 * Vertical ground-plane elevation pattern. The upper hemisphere follows the
	 * half-wave dipole elevation shape, scaled to this model's peak gain;
	 * directions below the ground plane are strongly attenuated.
	 */
	public double gainDbiToward(double dx, double dy, double dz) {
		if (dy < -1.0e-6) return -120.0;
		double relative = HalfWaveDipole.gainDbi(dx, Math.abs(dy), dz) - HalfWaveDipole.MAX_GAIN_DBI;
		return Math.max(-120.0, gainDbi + relative);
	}
}

package dev.groundwave.propagation;

/**
 * Terrestrial HF groundwave link path loss between isotropic reference ports.
 *
 * <p>Combines coherent two-ray ground reflection with the complex Fresnel
 * reflection coefficient of average ground (epsr 13, sigma 0.005 S/m — the same
 * soil model used in the catalog NEC-2 runs) and a smooth near-field coupling
 * term. Unlike free-space loss plus far-field ground-mounted pattern lookups,
 * it does not produce negative-distance free-space gain or -120 dBi
 * "underground" pattern nulls when two antennas a few metres apart look at each
 * other slightly downward.
 *
 * <p>Calibrated against NEC-2 two-port transducer simulations at 7.1 MHz
 * (20.2 m horizontal dipoles, 12 mm wire, average ground) over 16 distances from
 * 1 m to 5 km and four height pairs (1.96/0.96 m, 5/5 m, 10/10 m, 2/10 m): RMS
 * error is about 2 dB across all 48 points (see GroundWaveTest).
 */
public final class GroundWave {
	private static final double EPSILON_0 = 8.8541878128e-12;
	private static final double SPEED_OF_LIGHT = FresnelDiffraction.SPEED_OF_LIGHT;
	/** Reference antenna-pair gain relative to the isotropic two-ray field sum (dB). */
	private static final double REFERENCE_PAIR_GAIN_DB = 3.5;

	private GroundWave() {
	}

	/**
	 * @param horizontalMeters horizontal separation of the two feeds
	 * @param height1Meters    transmit feed height above local ground
	 * @param height2Meters    receive feed height above local ground
	 * @param frequencyHz      carrier frequency in hertz
	 * @param horizontalPol    true for horizontal polarisation (TE reflection), false for vertical (TM)
	 * @return groundwave path loss in dB between reference antenna ports (never below 2 dB)
	 */
	public static double pathLossDb(double horizontalMeters, double height1Meters, double height2Meters,
			double frequencyHz, boolean horizontalPol) {
		double f = frequencyHz > 0.0 ? frequencyHz : 7_100_000.0;
		double lambda = SPEED_OF_LIGHT / f;
		double k = 2.0 * Math.PI / lambda;
		double dh = Math.max(0.5, Double.isFinite(horizontalMeters) ? horizontalMeters : 1.0);
		double h1 = Math.max(0.1, Double.isFinite(height1Meters) ? height1Meters : 1.0);
		double h2 = Math.max(0.1, Double.isFinite(height2Meters) ? height2Meters : 1.0);
		double r1 = Math.hypot(dh, h1 - h2);
		double r2 = Math.hypot(dh, h1 + h2);
		double grazing = Math.atan2(h1 + h2, dh);

		// Complex permittivity epsR - j * sigma / (omega * eps0).
		double epsRe = 13.0;
		double epsIm = -0.005 / (2.0 * Math.PI * f * EPSILON_0);
		double sin = Math.sin(grazing);
		double cos = Math.cos(grazing);

		// Root of (epsRe - cos^2) + j*epsIm.
		double ar = epsRe - cos * cos, ai = epsIm;
		double mag = Math.hypot(ar, ai);
		double sr = Math.sqrt(Math.max(0.0, (mag + ar) * 0.5));
		double si = Math.signum(ai) * Math.sqrt(Math.max(0.0, (mag - ar) * 0.5));

		double nr, ni, dr, di;
		if (horizontalPol) {
			// TE: (sin - sqrt) / (sin + sqrt)
			nr = sin - sr; ni = -si;
			dr = sin + sr; di = si;
		} else {
			// TM: (eps*sin - sqrt) / (eps*sin + sqrt)
			double esr = epsRe * sin, esi = epsIm * sin;
			nr = esr - sr; ni = esi - si;
			dr = esr + sr; di = esi + si;
		}
		double den = Math.max(1.0e-20, dr * dr + di * di);
		double gRe = (nr * dr + ni * di) / den;
		double gIm = (ni * dr - nr * di) / den;

		// E1 = e^{-j k r1} / r1, E2 = Gamma * e^{-j k r2} / r2
		double a1 = -k * r1, a2 = -k * r2;
		double e1r = Math.cos(a1) / r1, e1i = Math.sin(a1) / r1;
		double e2r = (Math.cos(a2) * gRe - Math.sin(a2) * gIm) / r2;
		double e2i = (Math.sin(a2) * gRe + Math.cos(a2) * gIm) / r2;
		double sumAbs = Math.hypot(e1r + e2r, e1i + e2i);
		double lIso = 20.0 * Math.log10((4.0 * Math.PI / lambda) / Math.max(1.0e-12, sumAbs));

		double slant = Math.max(0.5, Math.hypot(dh, h1 - h2));
		double nearFieldLoss = 12.0 / (1.0 + Math.pow(slant / 3.0, 2.5));
		return Math.max(2.0, lIso + nearFieldLoss - REFERENCE_PAIR_GAIN_DB);
	}
}

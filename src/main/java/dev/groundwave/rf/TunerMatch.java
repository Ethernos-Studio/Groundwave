package dev.groundwave.rf;

/** HamRadio 3.1.0 antenna/tuner impedance, reflection and SWR model (Apache-2.0). */
public final class TunerMatch {
	/** AT-100 relay/L-network matching range: up to about 10:1 load SWR. */
	public static final double LIMIT = 10.0;

	private TunerMatch() {
	}

	public static Z impedance(String type, long tx, long resonant, double height, double wetness, double conductors) {
		double r = switch (type) {
			case "gp" -> 36.0;
			case "yagi", "rotator_yagi" -> 28.0;
			case "horizontal_dipole" -> 73.0;
			case "upright_v" -> 58.0;
			case "portable_hf" -> 31.0;
			default -> 52.0;
		};
		double ratio = (double)tx / (double)Math.max(1L, resonant);
		double h = Math.max(0.0, height) * (double)tx / 2.99792458E8;
		double ground = Math.exp(-2.0 * h);
		double wet = Math.clamp(wetness, 0.0, 1.0);
		double near = Math.clamp(conductors, 0.0, 1.0);
		return new Z(r * (1.0 + ground * (0.15 + 0.12 * wet)) + 9.0 * near,
			900.0 * (ratio - 1.0 / ratio) + ground * (24.0 * wet - 11.0) + 33.0 * near);
	}

	public static double gamma(Z z) {
		return Math.hypot(z.r - 50.0, z.x) / Math.hypot(z.r + 50.0, z.x);
	}

	public static double swr(double gamma) {
		return gamma >= 1.0 ? Double.POSITIVE_INFINITY : (1.0 + gamma) / (1.0 - gamma);
	}

	public static double swr(String ant, long tx, long resonant) {
		return resonant <= 0L || tx <= 0L ? Double.POSITIVE_INFINITY
			: swr(gamma(impedance(ant, tx, resonant, 1000000.0, 0.0, 0.0)));
	}

	public static double feed(Z z, double db) {
		return gamma(z) * Math.pow(10.0, -Math.max(0.0, db) / 10.0);
	}

	public static Reflection vector(Z z, double db, long hz, long meters) {
		double a = z.r + 50.0;
		double b = z.x;
		double k = a * a + b * b;
		double re = ((z.r - 50.0) * a + b * b) / k;
		double im = 100.0 * b / k;
		double phase = Math.IEEEremainder(Math.PI * -4 * (double)hz * (double)meters / 2.4882774014E8,
			Math.PI * 2);
		double loss = Math.pow(10.0, -Math.max(0.0, db) / 10.0);
		return new Reflection(loss * (re * Math.cos(phase) - im * Math.sin(phase)),
			loss * (im * Math.cos(phase) + re * Math.sin(phase)));
	}

	public static Reading power(double watts, double gamma) {
		double g = Math.clamp(gamma, 0.0, 1.0);
		return new Reading(watts, watts * g * g);
	}

	public static double displayed(double g, double matchedAt) {
		return swr(matchedAt >= 0.0 ? Math.min(0.999, Math.abs(g - matchedAt) + 0.021) : g);
	}

	public static boolean matched(long tx, long saved, double swr) {
		return saved > 0L && Math.abs(tx - saved) <= Math.max(300L, saved / 1000L) && swr <= LIMIT;
	}

	/**
	 * Realistic relay/L/C insertion loss of an ATU match. Better (lower) SWR
	 * needs less loading; a badly mismatched load costs more, bounded to the
	 * 0.5–1.5 dB window used by the HF tuner model.
	 */
	public static double insertionLossDb(double swr) {
		double s = Double.isFinite(swr) ? Math.max(1.0, swr) : 20.0;
		return Math.clamp(0.5 + 0.45 * Math.log10(s), 0.5, 1.5);
	}

	public static double needle(double value, double target) {
		return value + 0.18 * (target - value);
	}

	public record Z(double r, double x) {
	}

	public record Reflection(double re, double im) {
		public double magnitude() {
			return Math.hypot(re, im);
		}

		public Reflection referencedTo(Reflection match) {
			double ar = 1.0 - match.re * re - match.im * im;
			double ai = match.im * re - match.re * im;
			double den = ar * ar + ai * ai;
			double br = re - match.re;
			double bi = im - match.im;
			return den <= 1.0E-12 ? new Reflection(1.0, 0.0)
				: new Reflection((br * ar + bi * ai) / den, (bi * ar - br * ai) / den);
		}
	}

	public record Reading(double forward, double reflected) {
		public double swr() {
			return forward <= 0.0 ? Double.NaN : TunerMatch.swr(Math.sqrt(reflected / forward));
		}
	}
}

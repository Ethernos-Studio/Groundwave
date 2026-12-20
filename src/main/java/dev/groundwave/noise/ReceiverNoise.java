package dev.groundwave.noise;

import dev.groundwave.ionosphere.PropagationProfile;

/**
 * ITU-R P.372 receiver noise following HamRadio 3.2.0 (Apache-2.0):
 * thermal + receiver + external terms kept as separate dBm powers so callers
 * can show a budget, with the legacy view available for comparison.
 */
public final class ReceiverNoise {
	public static final String DEFAULT = "rural";

	public record Parts(double thermal, double receiver, double external, int environment, boolean legacy) {
		public double total() {
			return sum(sum(thermal, receiver), external);
		}
	}

	public static double sum(double a, double b) {
		if (a == Double.NEGATIVE_INFINITY) return b;
		if (b == Double.NEGATIVE_INFINITY) return a;
		double hi = Math.max(a, b);
		return hi + 10.0 * Math.log10(1.0 + Math.pow(10.0, (Math.min(a, b) - hi) / 10.0));
	}

	public static Parts legacy(long hz, int bw, double weather, double thunder, int environment) {
		double thermal = -174.0 + 10.0 * Math.log10(bw);
		double receiver = thermal + 10.0 * Math.log10(Math.pow(10.0, 0.8) - 1.0);
		double old = thermal + 8.0 + (hz <= 30_000_000L ? 19.0 + weather : 5.0) + thunder;
		return new Parts(thermal, receiver,
			old + 10.0 * Math.log10(-Math.expm1(Math.log(10.0) * (thermal + 8.0 - old) / 10.0)),
			environment, true);
	}

	public static Parts parts(long hz, int bw, int environment, double daylight, double weather, double thunder) {
		double mhz = Math.max(0.3, hz * 1e-6);
		PropagationProfile p = PropagationProfile.current;
		double[] c = p.manMade()[(int)Math.clamp(environment, 0L, 3L)];
		double beyond = mhz <= 250.0 ? 0.0 : 20.0 * Math.log10(mhz / 250.0);
		double man = c[0] - c[1] * Math.log10(Math.min(mhz, 250.0)) - beyond;
		double galaxy = p.galactic()[0] - p.galactic()[1] * Math.log10(mhz);
		double atmosphere = interpolate(mhz, p) + Math.clamp(daylight, 0.0, 1.0) * 3.0 - beyond + thunder;
		double thermal = -174.0 + 10.0 * Math.log10(bw);
		double receiver = thermal + 10.0 * Math.log10(Math.pow(10.0, 0.8) - 1.0);
		return new Parts(thermal, receiver, thermal + sum(man, sum(galaxy, atmosphere)) + weather,
			environment, false);
	}

	public static double floor(long hz, int bw, int environment, double daylight, double weather, double thunder) {
		return parts(hz, bw, environment, daylight, weather, thunder).total();
	}

	private static double interpolate(double mhz, PropagationProfile p) {
		double[] frequency = p.atmosphereMhz();
		double[] factors = p.atmosphereFactor();
		for (int i = 1; i < frequency.length; i++) {
			if (mhz <= frequency[i]) {
				double t = Math.clamp(Math.log(mhz / frequency[i - 1]) / Math.log(frequency[i] / frequency[i - 1]),
					0.0, 1.0);
				return factors[i - 1] + t * (factors[i] - factors[i - 1]);
			}
		}
		return factors[factors.length - 1];
	}

	private ReceiverNoise() {
	}
}

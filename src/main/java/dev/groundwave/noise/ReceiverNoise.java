package dev.groundwave.noise;

/**
 * ITU-R P.372-style receiver noise floor from HamRadio 3.1.0 (Apache-2.0):
 * four environment categories, log-frequency interpolation of atmospheric
 * noise, galactic noise, daylight/weather/thunder terms and receiver NF.
 */
public final class ReceiverNoise {
	private static final double[][] EXTERNAL = {
		{53.6, 28.6}, {67.2, 27.7}, {72.5, 27.7}, {76.8, 27.7}
	};
	private static final double[] FREQUENCY = {1.0, 2.0, 4.0, 8.0, 16.0, 32.0, 64.0, 128.0, 250.0};
	private static final double[] ATMOSPHERE = {51.0, 46.0, 40.0, 33.0, 25.0, 16.0, 8.0, 1.0, -9.0};

	public static double floor(long hz, int bandwidthHz, int environment, double daylight,
			double weather, double thunder) {
		double mhz = Math.max(0.3, (double)hz * 1.0E-6);
		double[] c = EXTERNAL[(int)Math.clamp(environment, 0L, 3L)];
		double beyond = mhz <= 250.0 ? 0.0 : 20.0 * Math.log10(mhz / 250.0);
		double man = c[0] - c[1] * Math.log10(Math.min(mhz, 250.0)) - beyond;
		double galaxy = 52.0 - 23.0 * Math.log10(mhz);
		double atmosphere = interpolate(mhz) + Math.clamp(daylight, 0.0, 1.0) * 3.0 - beyond + thunder;
		double factor = addDbm(8.0, addDbm(man, addDbm(galaxy, atmosphere)));
		return -174.0 + 10.0 * Math.log10(bandwidthHz) + factor + weather;
	}

	private static double interpolate(double mhz) {
		for (int i = 1; i < FREQUENCY.length; ++i) {
			if (mhz <= FREQUENCY[i]) {
				double t = Math.clamp(Math.log(mhz / FREQUENCY[i - 1])
					/ Math.log(FREQUENCY[i] / FREQUENCY[i - 1]), 0.0, 1.0);
				return ATMOSPHERE[i - 1] + t * (ATMOSPHERE[i] - ATMOSPHERE[i - 1]);
			}
		}
		return ATMOSPHERE[ATMOSPHERE.length - 1];
	}

	private static double addDbm(double a, double b) {
		double high = Math.max(a, b);
		double low = Math.min(a, b);
		return high + 10.0 * Math.log10(1.0 + Math.pow(10.0, (low - high) / 10.0));
	}

	private ReceiverNoise() {
	}
}

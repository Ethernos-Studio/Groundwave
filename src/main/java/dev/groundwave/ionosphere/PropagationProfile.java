package dev.groundwave.ionosphere;

/**
 * Shared numeric propagation data from HamRadio 3.2.0 (Apache-2.0).
 * Defaults are the 3.1.0 values; callers may replace {@link #current} with a
 * validated loaded profile. No file IO is hidden in this core class.
 */
public record PropagationProfile(int schemaVersion, double[][] manMade, double[] galactic,
		double[] atmosphereMhz, double[] atmosphereFactor, double[] groundConductivity,
		double[] dLayer, double[] eLayer, double[] f1Layer, double[] f2Layer) {
	public static final PropagationProfile DEFAULT = new PropagationProfile(1,
		new double[][]{{53.6, 28.6}, {67.2, 27.7}, {72.5, 27.7}, {76.8, 27.7}},
		new double[]{52, 23},
		new double[]{1, 2, 4, 8, 16, 32, 64, 128, 250},
		new double[]{51, 46, 40, 33, 25, 16, 8, 1, -9},
		new double[]{4, .006, .009, .001, .003},
		new double[]{78000, 25000, 8e8, .065, .935},
		new double[]{110000, 28000, .35, 2.65},
		new double[]{178000, 22000, 36000, .12, .37, .23},
		new double[]{312000, 67000, 75000, 3.3, 4.3});
	public static volatile PropagationProfile current = DEFAULT;

	private static boolean vector(double[] values, int length, double min, double max) {
		if (values == null || values.length != length) return false;
		for (double x : values) if (!Double.isFinite(x) || x < min || x > max) return false;
		return true;
	}

	public boolean valid() {
		if (schemaVersion != 1 || manMade == null || manMade.length != 4
			|| !vector(galactic, 2, 0, 150) || !vector(atmosphereMhz, 9, .3, 1000)
			|| !vector(atmosphereFactor, 9, -100, 100) || !vector(groundConductivity, 5, 1e-6, 10)
			|| !vector(dLayer, 5, 0, 1e12) || !vector(eLayer, 4, 0, 500000)
			|| !vector(f1Layer, 6, 0, 500000) || !vector(f2Layer, 5, 0, 500000)) return false;
		for (var a : manMade) if (!vector(a, 2, 0, 150)) return false;
		for (int n = 1; n < atmosphereMhz.length; n++) if (atmosphereMhz[n] <= atmosphereMhz[n - 1]) return false;
		return dLayer[0] >= 60000 && dLayer[0] <= 100000 && dLayer[1] > 0 && dLayer[2] > 0
			&& dLayer[3] <= 1 && dLayer[4] <= 1 && eLayer[0] > 100000 && eLayer[1] > 0
			&& eLayer[2] <= 20 && eLayer[3] <= 20 && f1Layer[0] > eLayer[0] && f1Layer[2] > 0
			&& f1Layer[3] <= 1 && f1Layer[4] <= 1 && f1Layer[5] <= 1
			&& f2Layer[0] - f2Layer[1] > f1Layer[0] && f2Layer[2] > 0
			&& f2Layer[3] <= 20 && f2Layer[4] <= 20;
	}
}

package dev.groundwave.antenna;

/** Shared interpolation helpers for NEC frequency tables. */
final class NecTables {
	private NecTables() {
	}

	static double interpolate(double x, double[] xs, double[] ys) {
		if (xs.length == 0 || xs.length != ys.length) throw new IllegalArgumentException("bad NEC table");
		if (x <= xs[0]) return ys[0];
		int last = xs.length - 1;
		if (x >= xs[last]) return ys[last];
		for (int i = 1; i <= last; i++) {
			if (x <= xs[i]) {
				double t = (x - xs[i - 1]) / (xs[i] - xs[i - 1]);
				return ys[i - 1] + t * (ys[i] - ys[i - 1]);
			}
		}
		return ys[last];
	}
}

package dev.groundwave.propagation;

/**
 * HamRadio 3.1.0's surface/weather RF detail equations (Apache-2.0):
 * Fresnel ground bounce by material, ground-wave correction, image/two-ray
 * terms and microwave rain attenuation.
 */
public final class RfDetail {
	private RfDetail() {
	}

	public enum Ground {
		SEA(80.0, 4.0, 0.08),
		FRESH(75.0, 0.006, 0.11),
		SOIL(14.0, 0.009, 0.27),
		DRY(5.0, 0.001, 0.38),
		BUILT(7.0, 0.003, 0.5);

		private final double epsilon;
		private final double conductivity;
		private final double roughness;

		Ground(double epsilon, double conductivity, double roughness) {
			this.epsilon = epsilon;
			this.conductivity = conductivity;
			this.roughness = roughness;
		}

		public double epsilon() {
			return epsilon;
		}

		public double conductivity() {
			return conductivity;
		}

		public double roughness() {
			return roughness;
		}
	}

	public static double bounce(Ground material, double mhz, double elevation) {
		double s = Math.max(0.015, Math.sin(elevation));
		double cos2 = 1.0 - s * s;
		double k = material.epsilon - cos2;
		double j = material.conductivity / (Math.PI * 2 * mhz * 1_000_000.0 * 8.8541878128E-12);
		double root = Math.hypot(k, j);
		double a = Math.sqrt((root + k) / 2.0);
		double b = -Math.sqrt(Math.max(0.0, (root - k) / 2.0));
		double h = powerRatio(s, 0.0, a, b);
		double v = powerRatio(s * material.epsilon, -s * j, a, b);
		double wavelength = 2.99792458E8 / (mhz * 1_000_000.0);
		double r = Math.PI * 4 * material.roughness * s / wavelength;
		return Math.clamp(-10.0 * Math.log10(Math.max(1.0E-4, (h + v) * 0.5)) + 4.343 * r * r + 2.0, 2.0, 30.0);
	}

	private static double powerRatio(double x, double y, double a, double b) {
		return ((x - a) * (x - a) + (y - b) * (y - b)) / ((x + a) * (x + a) + (y + b) * (y + b));
	}

	public static double groundCorrection(Ground ground, double mhz, double meters) {
		if (ground == Ground.SEA || ground == Ground.SOIL) {
			return 0.0;
		}
		return Math.clamp(3.5 * Math.log10(0.009 / ground.conductivity)
			* Math.log1p(meters / 18000.0) * Math.sqrt(Math.max(0.15, mhz / 7.0)), 0.0, 45.0);
	}

	public static double groundImage(long hz, double height, double elevation, boolean vertical) {
		if (hz > 30_000_000L || elevation <= 0.0) {
			return 0.0;
		}
		double phase = Math.PI * 4 * (double)hz * height * Math.sin(elevation) / 2.99792458E8;
		double power = 1.2116 + (double)(vertical ? 1 : -1) * 0.92 * Math.cos(phase);
		return Math.clamp(10.0 * Math.log10(power), -5.0, 3.3);
	}

	public static double twoRayDb(double relativeDb, long gameTime, double phaseOffset) {
		if (relativeDb < -24.0 || relativeDb > 0.0) {
			return 0.0;
		}
		double a = Math.pow(10.0, relativeDb / 20.0);
		return 10.0 * Math.log10(Math.max(0.055,
			1.0 + a * a + 2.0 * a * Math.cos((double)gameTime * 0.134 + phaseOffset)));
	}

	public static double rainLoss(double mhz, double meters, boolean thunder) {
		return rainLoss(mhz, meters, thunder, 0.0, false);
	}

	public static double rainLoss(double mhz, double meters, boolean thunder, double elevation, boolean vertical) {
		return RainAttenuation.specific(mhz / 1000.0, thunder ? 28.0 : 6.0, elevation,
			vertical ? Math.PI / 2.0 : 0.0) * Math.min(10.0, meters / 1000.0);
	}

	public static double yagiElevation(long hz, double height) {
		double h = height * hz / 2.99792458E8;
		return Math.asin(Math.min(1.0, 1.0 / (4.0 * Math.max(0.25, h))));
	}

	public static double coupling(long hz, double separation) {
		double half = 2.99792458E8 / (2.0 * hz);
		return separation < half ? 3.0 - 2.0 * Math.max(0.0, separation) / half : 0.0;
	}
}

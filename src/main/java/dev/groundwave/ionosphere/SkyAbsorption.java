package dev.groundwave.ionosphere;

/**
 * Non-deviative D-layer absorption by numerically integrating electron
 * density and collision frequency along a ray through the 60–100 km shell.
 * Ported from HamRadio 3.1.0 (Apache-2.0), pure Java.
 */
public final class SkyAbsorption {
	public static final int MAX_SAMPLES = 32;

	public static int samplesPerSide(int hops) {
		return switch (hops) {
			case 1 -> 4;
			case 2 -> 3;
			case 3 -> 2;
			default -> throw new IllegalArgumentException("1–3 hops");
		};
	}

	public static double integrate(double mhz, double elevation, int points, Column column) {
		double omega = Math.PI * 2 * mhz * 1_000_000.0;
		double earth = Ionosphere.EARTH_RADIUS;
		double sin = Math.sin(elevation);
		double cos = Math.cos(elevation);
		double start = distance(sin, 60_000.0);
		double end = distance(sin, 100_000.0);
		double ds = (end - start) / (double)points;
		double total = 0.0;
		for (int j = 0; j < points; ++j) {
			double ray = start + ((double)j + 0.5) * ds;
			double h = Math.hypot(earth + ray * sin, ray * cos) - earth;
			Ionosphere.Column c = column.at(j, ray);
			double nu = 2_000_000.0 * Math.exp(-(h - 75_000.0) / 9_200.0);
			double ne = c.bandElectrons(SpaceWeather.Region.D, h);
			ne *= 0.82 + 0.1 * c.weather().absorption();
			total += 4.614E-5 * ne * nu / (omega * omega + nu * nu) * ds;
		}
		return total;
	}

	public static double shellLength(double elevation) {
		double sin = Math.sin(elevation);
		return distance(sin, 100_000.0) - distance(sin, 60_000.0);
	}

	private static double distance(double sin, double height) {
		double r = Ionosphere.EARTH_RADIUS;
		return Math.sqrt(r * r * sin * sin + 2.0 * r * height + height * height) - r * sin;
	}

	public static double turning(double ratio) {
		return 9.0 * Math.pow(Math.clamp(ratio, 0.0, 1.0), 3.0);
	}

	private SkyAbsorption() {
	}

	@FunctionalInterface
	public interface Column {
		Ionosphere.Column at(int index, double rayDistance);
	}
}

package dev.groundwave.ionosphere;

/**
 * Spherical geometry and a four-layer (D/E/F1/F2) Gaussian ionospheric column.
 * Ported from HamRadio 3.1.0 (Apache-2.0) with the Minecraft-specific runtime
 * removed. Coordinates are local Minecraft x/z offsets mapped onto a sphere;
 * callers can also construct {@link Geo} and {@link Field} directly.
 */
public final class Ionosphere {
	public static final double EARTH_RADIUS = 6_371_000.0;
	private static final double PLASMA_COEFFICIENT = 8.98;

	public static Geo offset(Geo origin, double bearing, double metres) {
		double a = Math.toRadians(origin.lat);
		double d = metres / EARTH_RADIUS;
		double s = Math.sin(a) * Math.cos(d) + Math.cos(a) * Math.sin(d) * Math.cos(bearing);
		double lat = Math.asin(Math.clamp(s, -1.0, 1.0));
		double lon = origin.lon + Math.toDegrees(Math.atan2(Math.sin(bearing) * Math.sin(d) * Math.cos(a),
			Math.cos(d) - Math.sin(a) * Math.sin(lat)));
		return new Geo(Math.toDegrees(lat), wrap(lon));
	}

	public static double surfaceDistance(Geo a, Geo b) {
		double dy = Math.toRadians(b.lat - a.lat) * 0.5;
		double dx = Math.toRadians(wrap(b.lon - a.lon)) * 0.5;
		double q = Math.pow(Math.sin(dy), 2.0)
			+ Math.cos(Math.toRadians(a.lat)) * Math.cos(Math.toRadians(b.lat)) * Math.pow(Math.sin(dx), 2.0);
		return 2.0 * EARTH_RADIUS * Math.asin(Math.sqrt(Math.clamp(q, 0.0, 1.0)));
	}

	public static double wrap(double degrees) {
		return Math.IEEEremainder(degrees, 360.0);
	}

	static double frequency(double density) {
		return PLASMA_COEFFICIENT * Math.sqrt(Math.max(0.0, density)) / 1_000_000.0;
	}

	static double disturbanceEnvelope(long clock) {
		double phase = (double)Math.floorMod(clock - 144_000L - 8_500L, 408_000L) / 4_500.0;
		return phase >= 1.0 ? 0.0 : Math.sin(Math.PI * phase);
	}

	public static double diagramRadius(double globeRadius, double altitude) {
		return globeRadius * (1.0 + Math.max(0.0, altitude) / 305_000.0);
	}

	private static Peak peak(SpaceWeather.Layer layer, double shift, double factor) {
		return new Peak(layer.height() + shift, layer.width(),
			Math.pow(layer.criticalMHz() * 1_000_000.0 / PLASMA_COEFFICIENT, 2.0) * factor);
	}

	private static double density(Peak p, double altitude) {
		double u = (altitude - p.height()) / (p.width() * 0.42);
		return Math.abs(u) > 7.0 ? 0.0 : p.electrons() * Math.exp(-0.5 * u * u);
	}

	private Ionosphere() {
	}

	public record Geo(double lat, double lon) {
	}

	public record Peak(double height, double width, double electrons) {
	}

	/**
	 * A global horizontal region (typically one Minecraft world) and a clock in
	 * game ticks. {@code at(x,z)} maps local Minecraft x/z coordinates to the
	 * virtual Earth.
	 */
	public record Field(long clock, double latitude, double longitude, double scale) {
		public Geo at(double x, double z) {
			return Ionosphere.offset(new Geo(latitude, longitude), Math.atan2(x, -z), Math.hypot(x, z) * scale);
		}

		public double subsolarLongitude() {
			return Ionosphere.wrap(longitude + (double)(6000 - Math.floorMod(clock, 24000)) * 360.0 / 24000.0);
		}

		public Column at(Geo geo) {
			double phase = Math.toRadians(Ionosphere.wrap(geo.lon - longitude));
			long localClock = clock + Math.round(phase / (Math.PI * 2) * 24000.0);
			SpaceWeather.Conditions w = SpaceWeather.at(clock, localClock, geo.lat);
			double lat = Math.toRadians(geo.lat);
			double lon = Math.toRadians(geo.lon);
			double quiet = 0.075 * Math.sin(6.0 * lat + 3.0 * lon) * Math.cos(7.0 * lon - 4.0 * lat);
			double tid = Ionosphere.disturbanceEnvelope(clock)
				* Math.sin(40.0 * lat + 38.0 * lon - (double)clock * (Math.PI * 2) / 1750.0);
			double shift = tid * 11000.0 + 5500.0 * Math.cos(3.0 * lat) * Math.cos(2.0 * lon);
			double mod = 1.0 + 0.1 * Math.cos(2.0 * lat) * Math.sin(2.0 * lon) + quiet + tid * 0.27;
			SpaceWeather.Layer d = w.layer(SpaceWeather.Region.D);
			double year = Math.PI * 2 * (double)Math.floorMod(Math.floorDiv(clock, 24000), 365) / 365.0;
			double decl = 0.409 * Math.sin(year - 1.38);
			double hour = (double)(localClock - 6000L) * (Math.PI * 2) / 24000.0;
			double zenith = Math.sin(lat) * Math.sin(decl) + Math.cos(lat) * Math.cos(decl) * Math.cos(hour);
			double twilight = Math.clamp((zenith - 0.025) / 0.23, 0.0, 1.0);
			double daylight = twilight * twilight * (3.0 - 2.0 * twilight);
			var dProfile = PropagationProfile.current.dLayer();
			double dne = (dProfile[3] + dProfile[4] * w.sunlight() * daylight) * dProfile[2]
				* (1.0 + 0.028 * w.absorption()) * (1.0 + quiet);
			SpaceWeather.Layer e = w.layer(SpaceWeather.Region.E);
			SpaceWeather.Layer f1 = w.layer(SpaceWeather.Region.F1);
			SpaceWeather.Layer f2 = w.layer(SpaceWeather.Region.F2);
			return new Column(w, new Peak(d.height(), d.width(), dne),
				Ionosphere.peak(e, shift * 0.1, mod),
				Ionosphere.peak(f1, shift * 0.45, mod),
				Ionosphere.peak(f2, shift, mod), tid);
		}

		public Geo slice(double angle) {
			double x = -Math.cos(angle);
			double north = -Math.sin(angle);
			return new Geo(Math.toDegrees(Math.asin(Math.clamp(north, -1.0, 1.0))),
				Ionosphere.wrap(subsolarLongitude() + (x >= 0.0 ? 0.0 : 180.0)));
		}
	}

	public record Column(SpaceWeather.Conditions weather, Peak d, Peak e, Peak f1, Peak f2, double disturbance) {
		public Peak peak(SpaceWeather.Region region) {
			return switch (region) {
				case D -> d;
				case E -> e;
				case F1 -> f1;
				case F2 -> f2;
			};
		}

		public double electrons(double altitude) {
			return Ionosphere.density(d, altitude) + Ionosphere.density(e, altitude)
				+ Ionosphere.density(f1, altitude) + Ionosphere.density(f2, altitude);
		}

		public double bandElectrons(SpaceWeather.Region region, double altitude) {
			return Ionosphere.density(peak(region), altitude);
		}

		public double absorption() {
			return weather.absorption() * Math.clamp(d.electrons() / PropagationProfile.current.dLayer()[2],
				0.04, 1.7);
		}

		public double contrast() {
			return disturbance;
		}
	}
}

package dev.groundwave.ionosphere;

import java.util.ArrayList;

/**
 * Deterministic built-in space-weather clock (HamRadio 3.1.0 behaviour,
 * Apache-2.0). The Minecraft {@code ServerLevel} cache and satellite latitude
 * lookup were removed; callers pass game ticks and geographic latitude.
 */
public final class SpaceWeather {
	static final long DAY = 24000L;

	public static Conditions at(long clock, double latitude) {
		return at(clock, clock, latitude);
	}

	public static Conditions at(long clock, long localClock, double latitude) {
		long day = Math.floorDiv(clock, 24000L);
		double tick = Math.floorMod(clock, 24000L);
		double localTick = Math.floorMod(localClock, 24000L);
		double solar = Math.sin(localTick * (Math.PI * 2) / 24000.0);
		double sunlight = Math.clamp(solar, 0.0, 1.0);
		double ionization = 0.5 + 0.5 * Math.sin((localTick - 1650.0) * (Math.PI * 2) / 24000.0);
		double heightened = pulse((double)(Math.floorMod(day, 83) * 24000L) + tick, 264000.0, 192000.0);
		double flare = pulse((double)(Math.floorMod(day, 9) * 24000L) + tick, 99750.0, 1000.0);
		double geomagnetic = pulse((double)(Math.floorMod(day, 23) * 24000L) + tick, 296500.0, 28000.0);
		double protons = pulse((double)(Math.floorMod(day, 31) * 24000L) + tick, 504000.0, 20000.0);
		double polar = Math.clamp((Math.abs(latitude) - 55.0) / 20.0, 0.0, 1.0);
		var f2 = PropagationProfile.current.f2Layer();
		double height = f2[0] - f2[1] * ionization + 20000.0 * heightened + 18000.0 * geomagnetic;
		double critical = (f2[3] + f2[4] * ionization) * (1.0 + 0.32 * heightened) * (1.0 - 0.34 * geomagnetic);
		double absorption = 1.5 + 7.0 * sunlight + 32.0 * flare * sunlight + 17.0 * protons * polar + 4.5 * geomagnetic;
		double noise = 3.0 * flare * sunlight + 2.5 * geomagnetic;
		double sporadicE = pulse((double)(Math.floorMod(day, 7) * 24000L) + tick, 52700.0, 3400.0);
		ArrayList<String> events = new ArrayList<>();
		if (heightened > 0.0) events.add("太阳活动增强");
		if (flare > 0.0) events.add("太阳耀斑");
		if (geomagnetic > 0.0) events.add("地磁暴");
		if (protons > 0.0) events.add("太阳质子事件");
		if (sporadicE > 0.0) events.add("偶发 E 层增强");
		if (Ionosphere.disturbanceEnvelope(clock) > 0.03) events.add("行进电离层扰动");
		return new Conditions(sunlight, height, critical, absorption, noise,
			events.isEmpty() ? "平静" : String.join("、", events), sporadicE);
	}

	private static double pulse(double tick, double start, double duration) {
		double phase = (tick - start) / duration;
		return phase <= 0.0 || phase >= 1.0 ? 0.0 : Math.sin(Math.PI * phase);
	}

	public record Conditions(double sunlight, double height, double criticalMHz, double absorption,
			double extraNoise, String event, double sporadicE) {
		public Conditions(double sunlight, double height, double criticalMHz, double absorption,
				double extraNoise, String event) {
			this(sunlight, height, criticalMHz, absorption, extraNoise, event, 0.0);
		}

		public Layer layer(Region region) {
			return switch (region) {
				case D -> {
					var a = PropagationProfile.current.dLayer();
					yield new Layer(region, a[0], 0.0, absorption, a[1]);
				}
				case E -> {
					var a = PropagationProfile.current.eLayer();
					yield new Layer(region, a[0], a[2] + a[3] * Math.sqrt(sunlight), 0.0, a[1]);
				}
				case F1 -> {
					var a = PropagationProfile.current.f1Layer();
					yield new Layer(region, a[0] + a[1] * sunlight,
						sunlight > a[3] ? criticalMHz * (a[4] + a[5] * sunlight) : 0.0, 0.0, a[2]);
				}
				case F2 -> new Layer(region, height, criticalMHz, 0.0, PropagationProfile.current.f2Layer()[2]);
			};
		}

		public double density(Region region, double incidence) {
			return switch (region) {
				case D -> 0.7 * incidence * Math.sqrt(sunlight) + 0.025 * absorption * incidence;
				case E -> 0.05 + 0.48 * incidence * Math.sqrt(sunlight) + 0.65 * sporadicE;
				case F1 -> 0.7 * incidence * layer(region).criticalMHz() / 4.6;
				case F2 -> (0.27 + 0.73 * Math.sqrt(incidence)) * criticalMHz / 7.6;
			};
		}
	}

	public record Layer(Region region, double height, double criticalMHz, double absorption, double width) {
	}

	public enum Region {
		D, E, F1, F2
	}
}

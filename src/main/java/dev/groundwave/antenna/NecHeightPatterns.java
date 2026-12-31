package dev.groundwave.antenna;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Height-dependent NEC-2 gain patterns for mounted antennas. The pack contains
 * full 3D patterns at 1, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10, 12, 15, 20, 25 and
 * 30 m above average ground, including the metal mast for the Yagis. Gains are
 * interpolated linearly in dB between the two nearest heights.
 */
public final class NecHeightPatterns {
	public static final double[] HEIGHTS = {1.0, 1.5, 2.0, 2.5, 3.0, 4.0, 5.0, 6.0, 8.0, 10.0, 12.0, 15.0, 20.0, 25.0, 30.0};
	private static final Map<String, NecPattern[]> CACHE = new ConcurrentHashMap<>();

	private NecHeightPatterns() {
	}

	public static double gainDbi(String baseId, double heightMeters, double azimuthDeg, double elevationDeg) {
		double h = Double.isFinite(heightMeters) ? heightMeters : HEIGHTS[0];
		if (h <= HEIGHTS[0]) return patterns(baseId)[0].gainDbi(azimuthDeg, elevationDeg);
		int last = HEIGHTS.length - 1;
		if (h >= HEIGHTS[last]) return patterns(baseId)[last].gainDbi(azimuthDeg, elevationDeg);
		int upper = 1;
		while (upper < last && HEIGHTS[upper] < h) upper++;
		int lower = upper - 1;
		double t = (h - HEIGHTS[lower]) / (HEIGHTS[upper] - HEIGHTS[lower]);
		double a = patterns(baseId)[lower].gainDbi(azimuthDeg, elevationDeg);
		double b = patterns(baseId)[upper].gainDbi(azimuthDeg, elevationDeg);
		return a + (b - a) * t;
	}

	public static double maxGainDbi(String baseId, double heightMeters) {
		double h = Double.isFinite(heightMeters) ? heightMeters : HEIGHTS[0];
		int index = 0;
		double best = Double.POSITIVE_INFINITY;
		for (int i = 0; i < HEIGHTS.length; i++) {
			double d = Math.abs(HEIGHTS[i] - h);
			if (d < best) { best = d; index = i; }
		}
		return patterns(baseId)[index].maxGainDbi();
	}

	private static NecPattern[] patterns(String baseId) {
		return CACHE.computeIfAbsent(baseId, id -> {
			NecPattern[] out = new NecPattern[HEIGHTS.length];
			for (int i = 0; i < HEIGHTS.length; i++) {
				out[i] = NecPatternLibrary.require(id + "@H" + String.format(Locale.ROOT, "%.1f", HEIGHTS[i]));
			}
			return out;
		});
	}
}

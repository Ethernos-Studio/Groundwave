package dev.groundwave.propagation;

/** Pure static weather helpers from HamRadio 3.1.0 (Apache-2.0). */
public final class WeatherPhysics {
	private WeatherPhysics() {
	}

	public static double dust(double days) {
		double x = Math.clamp(days / 7.0, 0.0, 2.0);
		return Math.exp(-0.5815754049028404 * x - 0.11157177565710488 * x * x);
	}

	public static double fluctuation(long ticks, int seed) {
		return 4.5 * Math.sin((double)ticks / 67.0 + (double)(seed % 1000))
			+ 2.5 * Math.sin((double)ticks / 211.0 - (double)(seed % 400));
	}

	public static int dustLevel(long age) {
		return (int)Math.clamp(Math.ceil((1.0 - dust((double)age / 24000.0)) * 5.0), 0.0, 4.0);
	}

	public static boolean solarEvent(long tick) {
		long day = Math.floorDiv(tick, 24000);
		return Math.floorMod(day * day * 31L + day * 7L + 11L, 83) < 5
			&& Math.floorMod(tick, 24000) < 13000;
	}

	public static double lightningNoise(long tick) {
		long slot = tick / 32L;
		long x = slot * -7046029254386353131L ^ slot >>> 4;
		return x >>> 58 < 11L ? 20.0 * Math.exp((double)(-Math.floorMod(tick, 32)) / 9.0) : 0.0;
	}
}

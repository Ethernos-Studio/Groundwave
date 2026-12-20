package dev.groundwave.rf;

import dev.groundwave.propagation.WeatherPhysics;

/**
 * HamRadio 3.1.0's pure RF/physics helpers kept as a compatibility baseline
 * (Apache-2.0). Groundwave's newer P.526/Deygout/Skywave models live alongside
 * these; existing HamRadio callers can keep using these exact formulas.
 */
public final class RadioPhysics {
	public static final long BATTERY_CAPACITY = 300000L;
	public static final long HAND_CAPACITY = 30000L;
	private static final double[] MHZ = {30.0, 50.0, 150.0, 220.0, 450.0, 900.0, 1500.0, 1800.0, 2500.0};
	private static final double[] DB100FT = {1.2, 1.5, 2.6, 3.2, 4.5, 6.6, 8.6, 9.4, 11.3};

	private RadioPhysics() {
	}

	public static long wireMeters(int x, int y, int z) {
		long xx = (long)x * x;
		long yy = (long)y * y;
		long zz = (long)z * z;
		if (xx > Long.MAX_VALUE - yy || xx + yy > Long.MAX_VALUE - zz) {
			return (long)Math.ceil(Math.hypot(Math.hypot(x, z), y));
		}
		long sq = xx + yy + zz;
		long root = (long)Math.sqrt(sq);
		if (root > 3037000499L || root * root > sq) {
			--root;
		}
		return root * root == sq ? root : root + 1L;
	}

	public static boolean micInRange(double squaredDistance) {
		return squaredDistance <= 100.0;
	}

	public static double powerEfficiency(long length) {
		return Math.exp(-0.0015 * (double)Math.max(0L, length));
	}

	public static long txEnergy(double watts, boolean portable) {
		return portable ? 18L + (long)Math.ceil(8.0 * watts) : 165L + (long)Math.ceil(5.5 * watts);
	}

	public static long charge(long amount, long offered, long length, long capacity) {
		return Math.min(Math.max(0L, capacity - amount),
			(long)Math.floor((double)offered * powerEfficiency(length)));
	}

	public static long draw(long delivered, long length) {
		return (long)Math.ceil((double)delivered / powerEfficiency(length));
	}

	public static boolean daylight(long time) {
		return Math.floorMod(time, 24000) < 12000;
	}

	public static double freeSpace(double mhz, double meters) {
		return 32.4478 + 20.0 * Math.log10(mhz) + 20.0 * Math.log10(Math.max(1.0, meters) / 1000.0);
	}

	/** HamRadio's 100-ft table interpolation with sqrt extrapolation outside it. */
	public static double coax(double mhz, long meters) {
		double db = DB100FT[0] * Math.sqrt(mhz / MHZ[0]);
		for (int i = 1; i < MHZ.length && mhz > MHZ[0]; ++i) {
			double f = Math.min(1.0, Math.log(mhz / MHZ[i - 1]) / Math.log(MHZ[i] / MHZ[i - 1]));
			db = DB100FT[i - 1] + (DB100FT[i] - DB100FT[i - 1]) * f;
			if (f < 1.0) break;
		}
		if (mhz > MHZ[MHZ.length - 1]) {
			db *= Math.sqrt(mhz / MHZ[MHZ.length - 1]);
		}
		return db * (double)meters / 30.48;
	}

	public static double dishGain(double cosine) {
		return 25.8 + 10.0 * Math.log10(1.0E-6 + 0.999999 * Math.exp(-Math.log(2.0000020000039997)
			* Math.pow(Math.acos(Math.clamp(cosine, -1.0, 1.0)) / 0.39269908169872414, 2.0)));
	}

	public static double dipole(double axisCos) {
		double c = Math.min(1.0, Math.abs(axisCos));
		if (c > 0.9999) {
			return -28.0;
		}
		double a = Math.cos(Math.PI * c / 2.0) / Math.sqrt(1.0 - c * c);
		return 2.15 + Math.max(-30.0, 20.0 * Math.log10(a));
	}

	public static double yagi(double forwardCos, boolean portable) {
		double max = portable ? 6.0 : 10.0;
		return max + 10.0 * Math.log10(0.004 + 0.996 * Math.pow(Math.max(0.0, forwardCos), 4.0));
	}

	public static double wattsDbm(double watts) {
		return 30.0 + 10.0 * Math.log10(watts);
	}

	public static double addDbm(double a, double b) {
		double h = Math.max(a, b);
		double l = Math.min(a, b);
		return h + 10.0 * Math.log10(1.0 + Math.pow(10.0, (l - h) / 10.0));
	}

	public static double skywave(double mhz, double meters, boolean day) {
		return skywave(mhz, meters, day, 0L, 64.0);
	}

	public static double skywave(double mhz, double meters, boolean day, long tick, double altitude) {
		if (mhz > 30.0 || meters < 65000.0 || meters > 4300000.0) {
			return 1000000.0;
		}
		double layer = day ? 240000.0 : 315000.0;
		double activity = WeatherPhysics.solarEvent(tick) ? 1.36 : 1.0;
		double oblique = Math.hypot(meters, 2.0 * layer) / (2.0 * layer);
		double muf = Math.min(36.0, (day ? 7.3 : 3.1) * oblique * activity);
		double luf = (day ? 4.2 : 1.7) * Math.sqrt(oblique);
		if (mhz > muf * 1.17) {
			return 1000000.0;
		}
		double absorb = (day ? 8.0 : 2.5) * oblique * Math.pow(Math.max(0.5, luf / mhz), 1.65);
		return freeSpace(mhz, Math.hypot(meters, 2.0 * layer)) + 13.0 + absorb
			+ 12.0 * Math.pow(mhz / muf, 3.0) + Math.abs(meters / 1000000.0 - 1.6) * 4.0
			- Math.clamp((altitude - 64.0) / 200.0, 0.0, 3.0);
	}
}

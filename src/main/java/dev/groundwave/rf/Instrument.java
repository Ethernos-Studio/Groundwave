/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.rf;

import java.util.Locale;

public final class Instrument {
    public static double reference(long hz) {
        return hz <= 30000000L ? -73.0 : -93.0;
    }

    public static double sPosition(double dbm, long hz) {
        if (!Double.isFinite(dbm)) {
            return 0.0;
        }
        double over = dbm - Instrument.reference(hz);
        return over <= 0.0 ? 0.6 * Math.clamp(1.0 + over / 54.0, 0.0, 1.0) : 0.6 + 0.4 * Math.clamp(over / 60.0, 0.0, 1.0);
    }

    public static String sText(double dbm, long hz) {
        if (!Double.isFinite(dbm)) {
            return "\u2014";
        }
        int over = (int)Math.round(dbm - Instrument.reference(hz));
        return over > 0 ? "S9 +" + over + " dB" : "S" + Math.clamp((long)((int)Math.round(9.0 + (dbm - Instrument.reference(hz)) / 6.0)), 0, 9);
    }

    public static double swrPosition(double ratio) {
        if (Double.isNaN(ratio) || ratio < 1.0) {
            return 0.0;
        }
        return Math.min(1.0, (ratio - 1.0) / (ratio + 1.0) * 1.5);
    }

    public static String swrText(double ratio) {
        return ratio < 1.0 || Double.isNaN(ratio) ? "\u2014" : (ratio >= 99.0 ? "\u226599:1" : String.format(Locale.ROOT, "%.2f:1", ratio));
    }

    public static double approach(double previous, double target, double seconds) {
        double tau = target > previous ? 0.025 : 0.52;
        return previous + (target - previous) * -Math.expm1(-Math.clamp(seconds, 0.0, 0.1) / tau);
    }

    public static double foldback(double swr) {
        if (!Double.isFinite(swr)) {
            return 0.16;
        }
        if (swr <= 1.6) {
            return 1.0;
        }
        double g = (swr - 1.0) / (swr + 1.0);
        double start = 0.23076923076923078;
        return Math.max(0.16, 1.0 / (1.0 + 8.0 * (g * g - start * start)));
    }

    private Instrument() {
    }
}


package dev.groundwave.audio;

public final class ChannelRules {
    public static boolean open(int sq, double snr, double dbm, double required) {
        return sq == 0 || snr >= Math.max(required, (double)(sq - 1) * 2.5) && dbm >= (double)(-124 + sq * 3);
    }

    public static boolean receives(boolean routeFound, boolean extended, int sq, double snr, double dbm, double required) {
        if (!(routeFound && Double.isFinite(snr) && Double.isFinite(dbm))) {
            return false;
        }
        return extended ? dbm >= -160.0 && ChannelRules.open(sq, snr, dbm, required) : snr >= required && dbm >= (double)(-124 + sq * 3);
    }

    public static float gain(double signal) {
        return (float)(0.006 * Math.pow(10.0, (Math.clamp(signal, -180.0, 60.0) + 110.0) / 20.0));
    }

    public static boolean pass(long delta, int bandwidth) {
        return (double)Math.abs(delta) <= Math.min(1050.0, (double)Math.max(220, bandwidth / 2));
    }

    public static double offset(long carrier, long receiver, int txOscillator, int rxOscillator, double doppler) {
        double lo = (double)(Math.floorMod((long)rxOscillator - (long)txOscillator, 401) - 200) * 0.008;
        return (double)carrier - (double)receiver + lo + doppler;
    }

    private ChannelRules() {
    }
}


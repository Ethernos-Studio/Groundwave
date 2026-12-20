package dev.groundwave.audio;

public final class Hilbert {
    public static final int DELAY = 63;
    private static final int SIZE = 127;
    private static final double[] H = new double[127];
    private final double[] ring = new double[127];
    private int at;

    public void push(double value) {
        this.at = (this.at + 1) % 127;
        this.ring[this.at] = value;
    }

    public double real() {
        return this.ring[(this.at + 127 - 63) % 127];
    }

    public double imag() {
        double sum = 0.0;
        int j = this.at;
        for (int k = 0; k < 127; k += 2) {
            sum += H[k] * this.ring[j];
            if ((j -= 2) >= 0) continue;
            j += 127;
        }
        return sum;
    }

    static {
        for (int i = 0; i < 127; ++i) {
            int k = i - 63;
            if ((k & 1) == 0) continue;
            Hilbert.H[i] = 2.0 / (Math.PI * (double)k) * (0.42 - 0.5 * Math.cos(Math.PI * 2 * (double)i / 126.0) + 0.08 * Math.cos(Math.PI * 4 * (double)i / 126.0));
        }
    }
}


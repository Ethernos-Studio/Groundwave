package dev.groundwave.audio;

import java.util.Random;

public final class ChannelNoise {
    private final Random rng;
    private double crackle;

    public ChannelNoise(long seed) {
        this.rng = new Random(seed);
    }

    public void add(double[] i, double[] q, int n, double sigma, double storm) {
        double gain = this.envelope(sigma, storm);
        int n2 = n;
        i[n2] = i[n2] + gain * this.rng.nextGaussian();
        int n3 = n;
        q[n3] = q[n3] + gain * this.rng.nextGaussian();
    }

    public double microphone(double input, double sigma, double storm) {
        return Math.clamp(input + Math.clamp(this.envelope(sigma, storm) * this.rng.nextGaussian(), -0.08, 0.08), -0.999, 0.999);
    }

    private double envelope(double sigma, double storm) {
        if (storm > 0.0 && this.rng.nextDouble() < storm * 0.004) {
            this.crackle = Math.max(this.crackle, storm * (0.05 + 0.16 * this.rng.nextDouble()));
        }
        double gain = sigma + this.crackle;
        this.crackle *= 0.992;
        return gain;
    }
}

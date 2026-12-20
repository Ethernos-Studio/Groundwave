package dev.groundwave.audio;

public final class AntiAlias {
    private static final double[] TAPS = AntiAlias.kernel(127, 0.4046875);
    private final double[] samples = new double[TAPS.length];
    private int cursor;

    public double push(double x) {
        this.samples[this.cursor] = x;
        double value = 0.0;
        int n = this.cursor;
        for (int j = 0; j < TAPS.length; ++j) {
            value += TAPS[j] * this.samples[n];
            if (--n >= 0) continue;
            n = this.samples.length - 1;
        }
        if (++this.cursor == this.samples.length) {
            this.cursor = 0;
        }
        return value;
    }

    private static double sinc(double x) {
        return x == 0.0 ? 1.0 : Math.sin(Math.PI * x) / (Math.PI * x);
    }

    private static double window(double x) {
        return 0.42 + 0.5 * Math.cos(Math.PI * x) + 0.08 * Math.cos(Math.PI * 2 * x);
    }

    private static double[] kernel(int length, double cutoff) {
        int i;
        double[] taps = new double[length];
        double total = 0.0;
        int center = length / 2;
        for (i = 0; i < length; ++i) {
            double k = i - center;
            taps[i] = 2.0 * cutoff * AntiAlias.sinc(2.0 * cutoff * k) * AntiAlias.window(k / (double)center);
            total += taps[i];
        }
        i = 0;
        while (i < length) {
            int n = i++;
            taps[n] = taps[n] / total;
        }
        return taps;
    }

    public static double resampleAt(double[] in, int sourceRate, int targetRate, int index) {
        double x = (double)index * (double)sourceRate / (double)targetRate;
        double cutoff = 0.43 * Math.min(1.0, (double)targetRate / (double)sourceRate);
        int radius = Math.max(32, (int)Math.ceil(30.0 * (double)sourceRate / (double)targetRate));
        int first = (int)Math.ceil(x - (double)radius);
        int last = (int)Math.floor(x + (double)radius);
        double sum = 0.0;
        double weight = 0.0;
        for (int j = first; j <= last; ++j) {
            double d = x - (double)j;
            double w = 2.0 * cutoff * AntiAlias.sinc(2.0 * cutoff * d) * AntiAlias.window(d / (double)radius);
            sum += w * in[Math.clamp((long)j, 0, in.length - 1)];
            weight += w;
        }
        return sum / weight;
    }
}


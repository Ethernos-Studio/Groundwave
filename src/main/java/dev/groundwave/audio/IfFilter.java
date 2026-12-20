package dev.groundwave.audio;

public final class IfFilter {
    private final Biquad hiI = new Biquad();
    private final Biquad loI = new Biquad();
    private final Biquad hiQ = new Biquad();
    private final Biquad loQ = new Biquad();
    private double low = -1.0;
    private double high = -1.0;

    public void band(double low, double high) {
        if (this.low == low && this.high == high) {
            return;
        }
        this.low = low;
        this.high = high;
        this.hiI.configure(low, true);
        this.hiQ.configure(low, true);
        this.loI.configure(high, false);
        this.loQ.configure(high, false);
    }

    public double real(double i, double q) {
        this.loQ.next(this.hiQ.next(q));
        return this.loI.next(this.hiI.next(i));
    }

    private static final class Biquad {
        double a1;
        double a2;
        double b0;
        double b1;
        double b2;
        double z1;
        double z2;

        private Biquad() {
        }

        void configure(double hz, boolean high) {
            double w = Math.PI * 2 * hz / 16000.0;
            double c = Math.cos(w);
            double a = Math.sin(w) / Math.sqrt(2.0);
            double norm = 1.0 / (1.0 + a);
            this.b0 = (high ? 1.0 + c : 1.0 - c) * 0.5 * norm;
            this.b1 = (double)(high ? -2 : 2) * this.b0;
            this.b2 = this.b0;
            this.a1 = -2.0 * c * norm;
            this.a2 = (1.0 - a) * norm;
        }

        double next(double x) {
            double y = this.b0 * x + this.z1;
            this.z1 = this.b1 * x - this.a1 * y + this.z2;
            this.z2 = this.b2 * x - this.a2 * y;
            return y;
        }
    }
}


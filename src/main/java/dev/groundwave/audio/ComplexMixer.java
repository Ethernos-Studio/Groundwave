package dev.groundwave.audio;

public final class ComplexMixer {
    public static final int RATE = 16000;
    public static final double MAX_OFFSET = 1050.0;
    private final Hilbert hilbert = new Hilbert();
    private final AntiAlias antialias = new AntiAlias();
    private double phase;
    private double dc;
    private double offset;
    private double amplitude;
    private boolean initialized;

    public static boolean allowed(double hz) {
        return Double.isFinite(hz) && Math.abs(hz) <= 1050.0;
    }

    public void add(double sample, double gain, double hz, double[] i, double[] q, int at) {
        if (!(Double.isFinite(sample) && Double.isFinite(gain) && ComplexMixer.allowed(hz))) {
            return;
        }
        if (!this.initialized) {
            this.offset = hz;
            this.initialized = true;
        }
        this.offset += 0.003 * (Math.clamp(hz, -1050.0, 1050.0) - this.offset);
        double low = this.antialias.push(sample);
        this.dc += 0.041 * (low - this.dc);
        this.hilbert.push(low - this.dc);
        this.amplitude += (gain - this.amplitude) * (gain > this.amplitude ? 0.075 : 0.055);
        double re = this.hilbert.real();
        double im = this.hilbert.imag();
        double cos = Math.cos(this.phase);
        double sin = Math.sin(this.phase);
        int n = at;
        i[n] = i[n] + this.amplitude * (re * cos - im * sin);
        int n2 = at;
        q[n2] = q[n2] + this.amplitude * (re * sin + im * cos);
        this.phase += Math.PI * 2 * this.offset / 16000.0;
        if (this.phase > Math.PI * 2) {
            this.phase -= Math.PI * 2;
        }
        if (this.phase < 0.0) {
            this.phase += Math.PI * 2;
        }
    }
}


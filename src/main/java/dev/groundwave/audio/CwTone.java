package dev.groundwave.audio;

public final class CwTone {
    public static final long SAMPLE_NANOS = 62500L;
    private static final double STEP = 0.2748893571891069;
    private double phase;
    private double envelope;
    private double chirp;
    private boolean held;

    public double sample(boolean down, double level) {
        if (down && !this.held) {
            this.chirp = 14.0;
        }
        this.held = down;
        this.envelope += ((down ? level : 0.0) - this.envelope) * 0.034;
        double value = this.envelope * Math.sin(this.phase);
        this.phase += 0.2748893571891069 + Math.PI * 2 * this.chirp / 16000.0;
        this.chirp *= 0.986;
        if (this.phase >= Math.PI * 2) {
            this.phase -= Math.PI * 2;
        }
        return value;
    }

    public boolean ringing() {
        return this.envelope > 2.5E-4;
    }
}


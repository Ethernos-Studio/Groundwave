/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.aprs;

import java.util.Arrays;

public final class Afsk {
    public static final int RATE = 16000;
    public static final int FRAME = 320;

    public static Profile profile(long hz) {
        return hz == 10147600L ? Profile.HF : (hz >= 144000000L && hz <= 148000000L ? Profile.VHF : null);
    }

    private static int edge(int bit, Profile p) {
        return (bit * 16000 + p.baud - 1) / p.baud;
    }

    public static short[] modulate(boolean[] hdlc, Profile p) {
        short[] pcm = new short[Afsk.edge(hdlc.length, p)];
        double phase = 0.0;
        boolean tone = true;
        for (int b = 0; b < hdlc.length; ++b) {
            if (!hdlc[b]) {
                tone = !tone;
            }
            double step = Math.PI * 2 * (double)(tone ? p.mark : p.space) / 16000.0;
            int end = Afsk.edge(b + 1, p);
            for (int n = Afsk.edge(b, p); n < end; ++n) {
                pcm[n] = (short)Math.round(22000.0 * Math.sin(phase));
                if (!((phase += step) >= Math.PI * 2)) continue;
                phase -= Math.PI * 2;
            }
        }
        return pcm;
    }

    public static Ax25.Frame demodulate(short[] pcm, Profile p, int symbols) {
        Decoder rx = new Decoder(p, symbols);
        for (short x : pcm) {
            rx.push(x);
        }
        return rx.finish();
    }

    private Afsk() {
    }

    public static enum Profile {
        VHF(1200, 1200, 2200),
        HF(300, 1600, 1800);

        public final int baud;
        public final int mark;
        public final int space;

        private Profile(int baud, int mark, int space) {
            this.baud = baud;
            this.mark = mark;
            this.space = space;
        }
    }

    public static final class Decoder {
        private final Profile profile;
        private final boolean[] bits;
        private final double[][] bases;
        private int samples;
        private int symbol;
        private int offset;
        private double c1;
        private double s1;
        private double c2;
        private double s2;
        private boolean last = true;

        public Decoder(Profile p, int count) {
            this.profile = p;
            this.bits = new boolean[count];
            this.bases = Basis.TABLE[p.ordinal()];
        }

        public void push(double sample) {
            if (this.symbol >= this.bits.length) {
                return;
            }
            this.c1 += this.bases[0][this.offset] * sample;
            this.s1 += this.bases[1][this.offset] * sample;
            this.c2 += this.bases[2][this.offset] * sample;
            this.s2 += this.bases[3][this.offset] * sample;
            ++this.offset;
            if (++this.samples == Afsk.edge(this.symbol + 1, this.profile)) {
                boolean tone = this.c1 * this.c1 + this.s1 * this.s1 > this.c2 * this.c2 + this.s2 * this.s2;
                this.bits[this.symbol++] = tone == this.last;
                this.last = tone;
                this.s2 = 0.0;
                this.c2 = 0.0;
                this.s1 = 0.0;
                this.c1 = 0.0;
                this.offset = 0;
            }
        }

        public boolean[] bits() {
            return Arrays.copyOf(this.bits, this.symbol);
        }

        public Ax25.Frame finish() {
            return this.symbol == this.bits.length ? Ax25.decode(this.bits) : null;
        }
    }

    private static final class Basis {
        static final double[][][] TABLE = (double[][][])Arrays.stream(Profile.values()).map(Basis::make).toArray(x$0 -> new double[x$0][][]);

        private Basis() {
        }

        static double[][] make(Profile p) {
            double[][] v = new double[4][Afsk.edge(1, p)];
            for (int n = 0; n < v[0].length; ++n) {
                double a = Math.PI * 2 * (double)n * (double)p.mark / 16000.0;
                double b = Math.PI * 2 * (double)n * (double)p.space / 16000.0;
                v[0][n] = Math.cos(a);
                v[1][n] = Math.sin(a);
                v[2][n] = Math.cos(b);
                v[3][n] = Math.sin(b);
            }
            return v;
        }
    }
}


/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.audio;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

public final class SstvModem {
    private static final int RPM = 16;
    private static final int RATE = 16000;
    private static final double AVT_BIT = 9.7646;
    private static final double AVT_COUNT = 165.9982;

    private static Scan tone(double f, double ms) {
        return new Scan(-1, ms, f);
    }

    private static Scan scan(int channel, double ms) {
        return new Scan(channel, ms, 0.0);
    }

    private static List<Scan> header(SstvModes.Mode m) {
        int v;
        int k;
        ArrayList<Scan> s = new ArrayList<Scan>();
        if (m.narrow()) {
            s.add(SstvModem.tone(1900.0, 300.0));
            s.add(SstvModem.tone(2100.0, 100.0));
            s.add(SstvModem.tone(1900.0, 22.0));
            int v2 = m.vis() & 0x3F;
            for (int value : new int[]{45, 21, v2, 0x15 ^ v2}) {
                for (int bit = 0; bit < 6; ++bit) {
                    s.add(SstvModem.tone((value & 1 << bit) != 0 ? 1900.0 : 2100.0, 22.0));
                }
            }
            return s;
        }
        int count = m.layout() == SstvModes.Layout.AVT ? 3 : 1;
        for (k = 0; k < count; ++k) {
            s.add(SstvModem.tone(1900.0, 300.0));
            s.add(SstvModem.tone(1200.0, 10.0));
            s.add(SstvModem.tone(1900.0, 300.0));
            s.add(SstvModem.tone(1200.0, 30.0));
            v = m.vis();
            if (!m.wideVis() && (Integer.bitCount(v) & 1) != 0 ^ v == 6) {
                v |= 0x80;
            }
            for (int i = 0; i < (m.wideVis() ? 16 : 8); ++i) {
                s.add(SstvModem.tone((v & 1 << i) == 0 ? 1300.0 : 1100.0, 30.0));
            }
            s.add(SstvModem.tone(1200.0, 30.0));
        }
        if (m.layout() == SstvModes.Layout.AVT) {
            for (k = 31; k >= 0; --k) {
                v = 64 + k << 8 | 191 - k;
                s.add(SstvModem.tone(1900.0, 9.7646));
                for (int bit = 15; bit >= 0; --bit) {
                    s.add(SstvModem.tone((v & 1 << bit) == 0 ? 2200.0 : 1600.0, 9.7646));
                }
            }
            s.add(SstvModem.tone(0.0, 0.30514375));
        }
        if (m.layout() == SstvModes.Layout.SCOTTIE) {
            s.add(SstvModem.tone(1200.0, m.sync()));
        }
        return s;
    }

    public static int frameCount(SstvModes.Mode m) {
        return (int)Math.ceil((SstvModem.length(SstvModem.header(m)) + SstvModem.length(SstvModem.row(m, 0)) * (double)m.rows() / (double)m.step()) / 320.0);
    }

    private static double length(List<Scan> s) {
        double d = 0.0;
        for (Scan step : s) {
            d += step.ms * 16.0;
        }
        return d;
    }

    private static List<Scan> row(SstvModes.Mode m, int line) {
        ArrayList<Scan> s = new ArrayList<Scan>();
        double d = m.scan();
        double g = m.gap();
        double p = m.porch();
        if (m.layout() == SstvModes.Layout.SCOTTIE) {
            s.add(SstvModem.tone(1500.0, p));
            s.add(SstvModem.scan(1, d));
            s.add(SstvModem.tone(1500.0, g));
            s.add(SstvModem.scan(2, d));
            s.add(SstvModem.tone(1200.0, m.sync()));
            s.add(SstvModem.tone(1500.0, p));
            s.add(SstvModem.scan(0, d));
            return s;
        }
        if (m.sync() > 0.0) {
            s.add(SstvModem.tone(m.syncHz(), m.sync()));
        }
        if (p > 0.0) {
            s.add(SstvModem.tone(m.black(), p));
        }
        switch (m.layout()) {
            case MARTIN: {
                for (int c : new int[]{1, 2, 0}) {
                    s.add(SstvModem.scan(c, d));
                    s.add(SstvModem.tone(1500.0, g));
                }
                break;
            }
            case RGB: 
            case AVT: {
                for (int c = 0; c < 3; ++c) {
                    s.add(SstvModem.scan(c, d));
                    if (!(g > 0.0)) continue;
                    s.add(SstvModem.tone(1500.0, g));
                }
                break;
            }
            case PD: {
                for (int c : new int[]{3, 4, 5, 6}) {
                    s.add(SstvModem.scan(c, d));
                }
                break;
            }
            case MR: {
                for (int c : new int[]{3, 4, 5}) {
                    s.add(SstvModem.scan(c, c == 3 ? d : d * 0.5));
                    s.add(new Scan(-2, g, 0.0));
                }
                break;
            }
            case GRAY: {
                s.add(SstvModem.scan(3, d));
                break;
            }
            case ROBOT: {
                s.add(SstvModem.scan(3, d));
                if (m.vis() == 12 || m.vis() == 4) {
                    s.add(SstvModem.tone(1500.0, g * 0.75));
                    s.add(SstvModem.tone(1900.0, g * 0.25));
                    s.add(SstvModem.scan(4, d / 2.0));
                    s.add(SstvModem.tone(2300.0, g * 0.75));
                    s.add(SstvModem.tone(1900.0, g * 0.25));
                    s.add(SstvModem.scan(5, d / 2.0));
                    break;
                }
                s.add(SstvModem.tone((line & 1) == 0 ? 1500.0 : 2300.0, 4.5));
                s.add(SstvModem.tone(1900.0, 1.5));
                s.add(SstvModem.scan((line & 1) == 0 ? 4 : 5, d / 2.0));
                break;
            }
            default: {
                throw new IllegalStateException();
            }
        }
        return s;
    }

    private static double color(int rgb, int c) {
        int r = rgb >> 16 & 0xFF;
        int g = rgb >> 8 & 0xFF;
        int b = rgb & 0xFF;
        double y = 0.299 * (double)r + 0.587 * (double)g + 0.114 * (double)b;
        return Math.clamp(switch (c) {
            case 0 -> r;
            case 1 -> g;
            case 2 -> b;
            case 3 -> y;
            case 4 -> 128.0 + 0.713 * ((double)r - y);
            default -> 128.0 + 0.564 * ((double)b - y);
        }, 0.0, 255.0);
    }

    private static int u8(double n) {
        return Math.clamp(Math.round(n), 0, 255);
    }

    private static int rgb(double r, double g, double b) {
        return 0xFF000000 | SstvModem.u8(r) << 16 | SstvModem.u8(g) << 8 | SstvModem.u8(b);
    }

    private SstvModem() {
    }

    private record Scan(int channel, double ms, double tone) {
    }

    public static final class Decoder {
        private final Consumer<Image> completion;
        private final float[] history = new float[32768];
        private long time;
        private long zeroAt = -1L;
        private long anchor = -1L;
        private long avtDeadline = -1L;
        private long avtStart = -1L;
        private long manualAnchor = -1L;
        private double crossing = -100.0;
        private double previous;
        private double frequency;
        private double shift;
        private double leaderTone;
        private int leader;
        private int rows;
        private int headerKind;
        private int lastHeader;
        private int quiet;
        private SstvModes.Mode mode;
        private SstvModes.Mode manual;
        private int[][] channels;
        private BufferedImage image;
        private double start;
        private final DoubleConsumer progress;

        public Decoder(Consumer<Image> completion) {
            this(completion, d -> {});
        }

        public Decoder(Consumer<Image> completion, DoubleConsumer progress) {
            this.completion = completion;
            this.progress = progress;
        }

        public void select(SstvModes.Mode value) {
            this.reset();
            this.manual = value;
        }

        public void reset() {
            this.mode = null;
            this.image = null;
            this.channels = null;
            this.leader = 0;
            this.manualAnchor = -1L;
            this.avtStart = -1L;
            this.avtDeadline = -1L;
            this.anchor = -1L;
            this.zeroAt = -1L;
            this.previous = 0.0;
            this.frequency = 0.0;
            this.quiet = 0;
            this.lastHeader = 0;
            this.crossing = -100.0;
            this.progress.accept(0.0);
        }

        public void push(double s) {
            int hz;
            double f;
            long index = this.time++;
            if ((this.previous <= 0.0 && s > 0.0 || this.previous >= 0.0 && s < 0.0) && Math.abs(this.previous - s) > 0.003) {
                double hit = (double)(index - 1L) + this.previous / (this.previous - s);
                double period = hit - this.crossing;
                if (period >= 2.15 && period <= 27.0) {
                    this.frequency = 16000.0 / (2.0 * period);
                    this.zeroAt = index;
                    for (long n = Math.max(0L, Math.round(this.crossing)); n <= index; ++n) {
                        this.history[(int)n & this.history.length - 1] = (float)this.frequency;
                    }
                }
                this.crossing = hit;
            }
            this.previous = s;
            float f2 = this.history[(int)index & this.history.length - 1] = index - this.zeroAt < 36L ? (float)this.frequency : 0.0f;
            if (this.mode != null) {
                if (index - this.zeroAt > 4000L) {
                    this.reset();
                    return;
                }
                if ((index & 0xFL) == 0L) {
                    this.lines(index - 32L);
                }
                return;
            }
            if (this.anchor >= 0L) {
                if (this.headerKind == 1) {
                    if (index - this.anchor >= 10430L) {
                        this.decodeNarrow();
                    }
                    return;
                }
                if (index - this.anchor >= 4900L && this.lastHeader == 0) {
                    this.shift = this.average(this.anchor + 1200L, 320) - 1900.0;
                    if (Math.abs(this.shift) > 1075.0 || Math.abs(this.average(this.anchor + 4100L, 320) - 1900.0 - this.shift) > 65.0) {
                        this.anchor = -1L;
                        return;
                    }
                    this.lastHeader = 1;
                }
                if (index - this.anchor >= (long)(this.lastHeader == 2 ? 13600 : 9800)) {
                    this.decodeVis(index);
                }
                return;
            }
            if ((index & 7L) != 0L) {
                return;
            }
            if (this.avtDeadline >= index) {
                this.checkAvt(index - 40L);
                if (this.mode != null) {
                    return;
                }
            }
            if ((f = this.average(index - 38L, 12)) > 700.0 && f < 3150.0) {
                if (this.leader < 135) {
                    this.leader = Math.abs(f - this.leaderTone) < 40.0 ? ++this.leader : 0;
                    this.leaderTone = f;
                } else {
                    if (Math.abs(f - this.leaderTone + 700.0) < 130.0 || Math.abs(f - this.leaderTone - 200.0) < 65.0) {
                        this.headerKind = f > this.leaderTone ? 1 : 0;
                        this.anchor = this.findEdge(index - 38L, this.leaderTone, f);
                        this.shift = this.leaderTone - 1900.0;
                        this.lastHeader = 0;
                        this.leader = 0;
                        return;
                    }
                    if (Math.abs(f - this.leaderTone) > 875.0) {
                        this.leader = 0;
                    }
                }
            } else if (f < 100.0) {
                this.leader = 0;
            }
            if (this.manual != null && this.manual.sync() > 0.0 && this.leader < 100 && this.avtDeadline < index && Math.abs(f - (double)(hz = this.manual.syncHz())) < 55.0 && Math.abs(this.average(index - 150L, 24) - (double)hz) > 100.0) {
                long edge = this.findEdge(index - 38L, f > 1700.0 ? 2150.0 : 1600.0, hz);
                double syncOffset = this.manual.layout() == SstvModes.Layout.SCOTTIE ? 16.0 * (2.0 * this.manual.scan() + 2.0 * this.manual.porch()) : 0.0;
                double expected = SstvModem.length(SstvModem.row(this.manual, 0));
                if (this.manualAnchor >= 0L && Math.abs((double)(edge - this.manualAnchor) - expected) < 48.0) {
                    this.begin(this.manual, (double)edge - syncOffset, 0.0);
                    this.anchor = -1L;
                    return;
                }
                if (this.manualAnchor < 0L || edge - this.manualAnchor > 600L) {
                    this.manualAnchor = edge;
                }
            }
        }

        private double average(long from, int n) {
            double s = 0.0;
            for (int i = 0; i < n; ++i) {
                s += (double)this.history[(int)(from + (long)i) & this.history.length - 1];
            }
            return s / (double)n;
        }

        private long findEdge(long expected, double from, double to) {
            double mid = (from + to) * 0.5;
            long best = expected;
            double bestScore = -1.0E9;
            for (long x = expected - 50L; x <= expected + 50L; ++x) {
                double before = this.average(x - 12L, 10);
                double after = this.average(x + 2L, 10);
                double score = Math.abs(before - after) - Math.abs((before + after) * 0.5 - mid) * 2.0 - (double)Math.abs(x - expected) * 0.25;
                if (!(from > to ? before > after : before < after) || !(score > bestScore)) continue;
                best = x;
                bestScore = score;
            }
            return best;
        }

        private void begin(SstvModes.Mode selected, double at, double shift) {
            if (this.manual != null && this.manual != selected) {
                return;
            }
            this.mode = selected;
            this.start = at;
            this.shift = shift;
            this.image = new BufferedImage(this.mode.width(), this.mode.height(), 1);
            for (int[] c : this.channels = new int[7][this.mode.width()]) {
                Arrays.fill(c, 128);
            }
            this.rows = 0;
            this.avtStart = -1L;
            this.avtDeadline = -1L;
            this.progress.accept(0.001);
        }

        private void decodeVis(long index) {
            long stop = this.findEdge(this.anchor + 4960L, 1900.0 + this.shift, 1200.0 + this.shift);
            int bits = 0;
            for (int i = 0; i < 8; ++i) {
                double f = this.average(stop + 480L * (long)(i + 1) + 100L, 260) - this.shift;
                if (Math.abs(f - 1100.0) > 85.0 && Math.abs(f - 1300.0) > 85.0) {
                    this.anchor = -1L;
                    return;
                }
                if (!(f < 1200.0)) continue;
                bits |= 1 << i;
            }
            int length = 8;
            int code = bits & 0x7F;
            if (bits == 35) {
                if (index < stop + 8750L) {
                    this.lastHeader = 2;
                    return;
                }
                length = 16;
                for (int i = 8; i < 16; ++i) {
                    double f = this.average(stop + 480L * (long)(i + 1) + 100L, 260) - this.shift;
                    if (Math.abs(f - 1100.0) > 85.0 && Math.abs(f - 1300.0) > 85.0) {
                        this.anchor = -1L;
                        return;
                    }
                    if (!(f < 1200.0)) continue;
                    bits |= 1 << i;
                }
                code = bits;
            } else if ((Integer.bitCount(bits) & 1) != (code == 6 ? 1 : 0)) {
                this.anchor = -1L;
                return;
            }
            this.anchor = -1L;
            if (Math.abs(this.average(stop + 480L * (long)(length + 1) + 100L, 240) - this.shift - 1200.0) > 86.0) {
                return;
            }
            SstvModes.Mode choice = SstvModes.byVis(code);
            if (choice == null) {
                return;
            }
            double data = stop + 480L * (long)(length + 2);
            if (choice.layout() == SstvModes.Layout.AVT) {
                this.avtDeadline = (long)data + 120000L;
                this.avtStart = -1L;
                return;
            }
            this.begin(choice, data + (choice.layout() == SstvModes.Layout.SCOTTIE ? choice.sync() * 16.0 : 0.0), this.shift);
        }

        private void decodeNarrow() {
            long bit = this.anchor + 1600L;
            int value = 0;
            if (Math.abs(this.average(bit + 72L, 160) - this.shift - 1900.0) > 72.0) {
                this.anchor = -1L;
                return;
            }
            for (int k = 1; k <= 24; ++k) {
                double f = this.average(bit + (long)k * 352L + 80L, 170) - this.shift;
                if (Math.min(Math.abs(f - 1900.0), Math.abs(f - 2100.0)) > 78.0) {
                    this.anchor = -1L;
                    return;
                }
                if (!(f < 2000.0)) continue;
                int i = k - 1;
                value |= 1 << (3 - i / 6) * 6 + i % 6;
            }
            this.anchor = -1L;
            int code = value >> 6 & 0x3F;
            SstvModes.Mode selected = SstvModes.byVis(0x10000 | code);
            if (value >> 12 == 2901 && (value & 0x3F) == (0x15 ^ code) && selected != null) {
                this.begin(selected, bit + 8800L, this.shift);
            }
        }

        private void checkAvt(long edge) {
            if (this.avtStart < 0L) {
                if (Math.abs(this.average(edge - 112L, 92) - 1900.0 - this.shift) < 55.0 && Math.abs(this.average(edge + 12L, 22) - 2200.0 - this.shift) < 75.0) {
                    this.avtStart = this.findEdge(edge, 1900.0 + this.shift, 2200.0 + this.shift) - Math.round(156.2336);
                }
                return;
            }
            if ((double)edge < (double)this.avtStart + 2655.9712) {
                return;
            }
            int word = 0;
            for (int bit = 0; bit < 16; ++bit) {
                double f = this.average(this.avtStart + Math.round(((double)bit + 1.28) * 9.7646 * 16.0), 57) - this.shift;
                if (Math.min(Math.abs(f - 1600.0), Math.abs(f - 2200.0)) > 120.0) {
                    this.avtStart = -1L;
                    return;
                }
                word = word << 1 | (f < 1900.0 ? 1 : 0);
            }
            long at = this.avtStart;
            this.avtStart = -1L;
            int hi = word >> 8;
            int lo = word & 0xFF;
            if (hi >= 64 && hi <= 95 && hi + lo == 255) {
                this.begin(SstvModes.byVis(68), (double)at + ((double)(hi - 64 + 1) * 165.9982 + 0.30514375) * 16.0, this.shift);
            }
        }

        private void lines(long available) {
            long expected;
            List<Scan> scans = SstvModem.row(this.mode, this.rows);
            double end = this.start;
            for (Scan s : scans) {
                end += 16.0 * s.ms;
            }
            if ((double)available < end) {
                return;
            }
            double syncOffset = 0.0;
            int sync = this.mode.syncHz();
            for (Scan s : scans) {
                if (s.channel == -1 && s.tone == (double)sync) break;
                syncOffset += s.ms * 16.0;
            }
            long best = expected = Math.round(this.start + syncOffset);
            double bestScore = 95.0;
            for (long x = expected - 40L; this.mode.sync() > 0.0 && x <= expected + 40L; ++x) {
                double before = this.average(x - 10L, 6) - this.shift;
                double after = this.average(x + 7L, 12) - this.shift;
                double score = Math.abs(after - (double)sync) + 0.19 * (double)Math.abs(x - expected) + Math.max(0.0, (double)(sync + 120) - before);
                if (!(score < bestScore)) continue;
                bestScore = score;
                best = x;
            }
            double adjust = best - expected;
            double t = this.start + adjust;
            for (Scan s : scans) {
                if (s.channel >= 0) {
                    double step = 16.0 * s.ms / (double)this.mode.width();
                    for (int x = 0; x < this.mode.width(); ++x) {
                        long at = Math.round(t + ((double)x + 0.5) * step);
                        double f = this.average(at, 1) - this.shift;
                        this.channels[s.channel][x] = SstvModem.u8((f - (double)this.mode.black()) * (255.0 / (double)this.mode.span()));
                    }
                }
                t += 16.0 * s.ms;
            }
            SstvModes.Layout l = this.mode.layout();
            int out = this.rows * this.mode.vertical();
            if (l == SstvModes.Layout.ROBOT && this.mode.vis() == 8 && (this.rows & 1) == 1) {
                for (int x = 0; x < this.mode.width(); ++x) {
                    int prev = this.image.getRGB(x, out - 1) >> 16 & 0xFF;
                    this.image.setRGB(x, out - 1, Decoder.yuv(prev, this.channels[4][x], this.channels[5][x]));
                }
            }
            for (int x = 0; x < this.mode.width(); ++x) {
                int y = this.channels[3][x];
                int p = switch (l) {
                    case SstvModes.Layout.PD, SstvModes.Layout.MR, SstvModes.Layout.ROBOT -> {
                        if (l == SstvModes.Layout.ROBOT && this.mode.vis() == 8 && (this.rows & 1) == 0) {
                            yield SstvModem.rgb(y, y, y);
                        }
                        yield Decoder.yuv(y, this.channels[4][x], this.channels[5][x]);
                    }
                    case SstvModes.Layout.GRAY -> SstvModem.rgb(y, y, y);
                    default -> SstvModem.rgb(this.channels[0][x], this.channels[1][x], this.channels[2][x]);
                };
                for (int j = 0; j < this.mode.vertical(); ++j) {
                    this.image.setRGB(x, out + j, p);
                }
                if (l != SstvModes.Layout.PD) continue;
                this.image.setRGB(x, out + 1, Decoder.yuv(this.channels[6][x], this.channels[4][x], this.channels[5][x]));
            }
            this.rows += this.mode.step();
            this.start = end + adjust * 0.35;
            this.progress.accept((double)this.rows / (double)this.mode.rows());
            if (this.rows >= this.mode.rows()) {
                this.completion.accept(new Image(this.mode, this.image));
                this.reset();
            }
        }

        private static int yuv(int y, int cr, int cb) {
            return SstvModem.rgb((double)y + 1.402 * (double)(cr - 128), (double)y - 0.714136 * (double)(cr - 128) - 0.344136 * (double)(cb - 128), (double)y + 1.772 * (double)(cb - 128));
        }
    }

    public record Image(SstvModes.Mode mode, BufferedImage pixels) {
    }

    public static final class Encoder {
        private final SstvModes.Mode mode;
        private final int[] image;
        private int row = -1;
        private int segment;
        private int pixel;
        private int left;
        private double position;
        private double phase;
        private double delta;
        private double channelFrequency;
        private List<Scan> scans;

        /*
         * WARNING - Removed try catching itself - possible behaviour change.
         */
        public Encoder(SstvModes.Mode mode, BufferedImage source) {
            this.mode = mode;
            BufferedImage resized = new BufferedImage(mode.width(), mode.height(), 1);
            Graphics2D g = resized.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.drawImage(source, 0, 0, mode.width(), mode.height(), null);
            }
            finally {
                g.dispose();
            }
            this.image = resized.getRGB(0, 0, mode.width(), mode.height(), null, 0, mode.width());
            this.scans = SstvModem.header(mode);
        }

        public byte[] next() {
            int n;
            byte[] frame = new byte[320];
            for (n = 0; n < frame.length && (this.left != 0 || this.segment()); ++n) {
                frame[n] = this.delta == 0.0 ? (byte)0 : PcmCompanding.encode((int)(22000.0 * Math.sin(this.phase)));
                this.phase += this.delta;
                if (this.phase >= Math.PI * 2) {
                    this.phase -= Math.PI * 2;
                }
                --this.left;
            }
            return n == 0 ? null : frame;
        }

        private boolean segment() {
            while (this.left == 0) {
                double f;
                int steps;
                if (this.segment >= this.scans.size()) {
                    int n = this.row = this.row < 0 ? 0 : this.row + this.mode.step();
                    if (this.row >= this.mode.rows()) {
                        return false;
                    }
                    this.scans = SstvModem.row(this.mode, this.row);
                    this.segment = 0;
                    this.pixel = 0;
                }
                Scan s = this.scans.get(this.segment);
                int n = steps = s.channel < 0 ? 1 : this.mode.width();
                this.channelFrequency = f = s.channel == -2 ? this.channelFrequency : (s.channel < 0 ? s.tone : (double)this.mode.black() + (double)this.mode.span() * this.value(s.channel, this.pixel) / 255.0);
                double next = this.position + 16.0 * s.ms / (double)steps;
                this.left = (int)(Math.round(next) - Math.round(this.position));
                this.position = next;
                this.delta = Math.PI * 2 * f / 16000.0;
                if (++this.pixel != steps) continue;
                this.pixel = 0;
                ++this.segment;
            }
            return true;
        }

        private double value(int c, int x) {
            int a = this.image[this.row * this.mode.vertical() * this.mode.width() + x];
            if (c == 6) {
                return SstvModem.color(this.image[(this.row + 1) * this.mode.width() + x], 3);
            }
            double first = SstvModem.color(a, c);
            return this.mode.vis() >= 256 ? first : (this.mode.step() == 2 && c >= 4 ? (first + SstvModem.color(this.image[(this.row + 1) * this.mode.width() + x], c)) * 0.5 : first);
        }
    }
}


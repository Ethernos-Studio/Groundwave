/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.audio;

import java.util.List;
import java.util.Locale;

public final class SstvModes {
    public static final List<Mode> MODES = List.of(SstvModes.m("Martin M1", 44, 320, 256, 1, Layout.MARTIN, 4.862, 0.572, 146.432, 0.572), SstvModes.m("Martin M2", 40, 320, 256, 1, Layout.MARTIN, 4.862, 0.572, 73.216, 0.572), SstvModes.m("Martin M3", 36, 320, 128, 2, Layout.MARTIN, 4.862, 0.572, 146.432, 0.572), SstvModes.m("Martin M4", 32, 320, 128, 2, Layout.MARTIN, 4.862, 0.572, 73.216, 0.572), SstvModes.m("Scottie S1", 60, 320, 256, 1, Layout.SCOTTIE, 9.0, 1.5, 138.24, 1.5), SstvModes.m("Scottie S2", 56, 320, 256, 1, Layout.SCOTTIE, 9.0, 1.5, 88.064, 1.5), SstvModes.m("Scottie DX", 76, 320, 256, 1, Layout.SCOTTIE, 9.0, 1.5, 345.6, 1.5), SstvModes.m("Robot 8 B/W", 2, 160, 120, 1, Layout.GRAY, 6.0, 2.0, 58.89709, 0.0), SstvModes.m("Robot 12 B/W", 6, 160, 120, 1, Layout.GRAY, 6.0, 2.0, 92.0, 0.0), SstvModes.m("Robot 24 B/W", 10, 320, 240, 1, Layout.GRAY, 7.0, 0.0, 93.0, 0.0), SstvModes.m("Robot 24", 4, 160, 120, 1, Layout.ROBOT, 6.0, 2.0, 92.0, 4.0), SstvModes.m("Robot 36", 8, 320, 240, 1, Layout.ROBOT, 9.0, 3.0, 88.0, 6.0), SstvModes.m("Robot 72", 12, 320, 240, 1, Layout.ROBOT, 9.0, 3.0, 138.0, 6.0), SstvModes.m("Wraase SC2-120", 63, 320, 256, 1, Layout.RGB, 5.52248, 0.5, 156.5, 0.0), SstvModes.m("Wraase SC2-180", 55, 320, 256, 1, Layout.RGB, 5.5437, 0.5, 235.0, 0.0), SstvModes.pd(50, 93, 320, 256, 0.286), SstvModes.pd(90, 99, 320, 256, 0.532), SstvModes.pd(120, 95, 640, 496, 0.19), SstvModes.pd(160, 98, 512, 400, 0.382), SstvModes.pd(180, 96, 640, 496, 0.286), SstvModes.pd(240, 97, 640, 496, 0.382), SstvModes.pd(290, 94, 800, 616, 0.286), SstvModes.pas(3, 113, 4800), SstvModes.pas(5, 114, 3200), SstvModes.pas(7, 115, 2400), SstvModes.m("AVT 90", 68, 320, 240, 1, Layout.AVT, 0.0, 0.0, 125.0, 0.0), SstvModes.m("Wraase SC2-60", 59, 320, 256, 1, Layout.RGB, 5.5006, 0.5, 78.128, 0.0), SstvModes.mp("MP73", 9507, 140.0), SstvModes.mp("MP115", 10531, 223.0), SstvModes.mp("MP140", 10787, 270.0), SstvModes.mp("MP175", 11299, 340.0), SstvModes.mr("MR73", 17699, 320, 256, 138.0), SstvModes.mr("MR90", 17955, 320, 256, 171.0), SstvModes.mr("MR115", 18723, 320, 256, 220.0), SstvModes.mr("MR140", 18979, 320, 256, 269.0), SstvModes.mr("MR175", 19491, 320, 256, 337.0), SstvModes.mr("ML180", 34083, 640, 496, 176.5), SstvModes.mr("ML240", 34339, 640, 496, 236.5), SstvModes.mr("ML280", 35107, 640, 496, 277.5), SstvModes.mr("ML320", 35363, 640, 496, 317.5), SstvModes.mp("MP73-N", 65538, 140.0), SstvModes.mp("MP110-N", 65540, 212.0), SstvModes.mp("MP140-N", 65541, 270.0), SstvModes.narrowRgb("MC110-N", 65556, 140.0), SstvModes.narrowRgb("MC140-N", 65557, 180.0), SstvModes.narrowRgb("MC180-N", 65558, 232.0));

    private static Mode m(String name, int v, int w, int r, int height, Layout l, double sync, double porch, double scan, double gap) {
        return new Mode(name, v, w, r, height, l, sync, porch, scan, gap);
    }

    private static Mode mp(String name, int v, double time) {
        return SstvModes.m(name, v, 320, 256, 1, Layout.PD, 9.0, 1.0, time, 0.0);
    }

    private static Mode mr(String name, int v, int w, int rows, double time) {
        return SstvModes.m(name, v, w, rows, 1, Layout.MR, 9.0, 1.0, time, 0.1);
    }

    private static Mode narrowRgb(String name, int v, double time) {
        return SstvModes.m(name, v, 320, 256, 1, Layout.RGB, 8.0, 0.5, time, 0.0);
    }

    private static Mode pd(int n, int v, int w, int h, double pixel) {
        return SstvModes.m("PD" + n, v, w, h, 1, Layout.PD, 20.0, 2.08, (double)w * pixel, 0.0);
    }

    private static Mode pas(int n, int v, int clk) {
        double u = 1000.0 / (double)clk;
        return SstvModes.m("Pasokon P" + n, v, 640, 496, 1, Layout.RGB, 25.0 * u, 5.0 * u, 640.0 * u, 5.0 * u);
    }

    static Mode byVis(int vis) {
        for (Mode mode : MODES) {
            if (mode.vis() != vis) continue;
            return mode;
        }
        return null;
    }

    private SstvModes() {
    }

    public record Mode(String name, int vis, int width, int rows, int vertical, Layout layout, double sync, double porch, double scan, double gap) {
        public int height() {
            return this.rows * this.vertical;
        }

        public int step() {
            return this.layout == Layout.PD ? 2 : 1;
        }

        public boolean narrow() {
            return this.vis >= 65536;
        }

        public boolean wideVis() {
            return this.vis >= 256 && !this.narrow();
        }

        public int syncHz() {
            return this.narrow() ? 1900 : 1200;
        }

        public int black() {
            return this.narrow() ? 2044 : 1500;
        }

        public int span() {
            return this.narrow() ? 256 : 800;
        }

        public String identifier() {
            return (this.narrow() ? "N-VIS " : (this.wideVis() ? "VIS-16 " : "VIS ")) + Integer.toHexString(this.vis & 0xFFFF).toUpperCase(Locale.ROOT);
        }
    }

    public static enum Layout {
        MARTIN,
        SCOTTIE,
        RGB,
        PD,
        ROBOT,
        GRAY,
        MR,
        AVT;

    }
}


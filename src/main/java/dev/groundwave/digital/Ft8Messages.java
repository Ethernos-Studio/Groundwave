/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.digital;

import java.util.List;
import java.util.Locale;


public final class Ft8Messages {
    private Ft8Messages() {
    }

    public static String normalize(String text) {
        return text.strip().toUpperCase(Locale.ROOT);
    }

    public static boolean call(String s) {
        return s.matches("[A-Z0-9/]{3,12}") && s.matches(".*[0-9].*") && s.matches(".*[A-Z].*") && !s.startsWith("/") && !s.endsWith("/") && !s.contains("//");
    }

    public static String locator(String value) {
        if (value == null) {
            return null;
        }
        String normalized = Ft8Messages.normalize(value);
        if (normalized.isEmpty()) {
            return normalized;
        }
        if (!normalized.matches("[A-R]{2}[0-9]{2}([A-X]{2}([0-9]{2})?)?")) {
            return null;
        }
        return Ft8Messages.grid(normalized.substring(0, 4)) ? normalized : null;
    }

    public static String grid4(String value) {
        String parsed = Ft8Messages.locator(value);
        return parsed == null || parsed.isEmpty() ? "" : parsed.substring(0, 4);
    }

    static String autoReply(String own, String peer, boolean called, String text, int snr, boolean rrr) {
        if (!Ft8Messages.call(own) || !Ft8Messages.standardText(text)) {
            return "";
        }
        Cq cq = Ft8Messages.cq(text);
        if (cq != null) {
            return peer.isEmpty() && !called ? Ft8Messages.standard(own, cq.call(), "", snr, rrr).get(1) : "";
        }
        String[] words = text.split(" ");
        if (!(own.equals(words[0]) && (peer.equals(words[1]) || called && peer.isEmpty()))) {
            return "";
        }
        List<String> frames = Ft8Messages.standard(own, words[1], "", snr, rrr);
        return switch (words[2]) {
            case "RR73", "RRR" -> frames.get(4);
            case "73" -> "";
            default -> words[2].startsWith("R") && !Ft8Messages.grid(words[2]) ? frames.get(3) : (Ft8Messages.grid(words[2]) ? frames.get(1) : frames.get(2));
        };
    }

    public static boolean grid(String s) {
        return s.matches("[A-R]{2}[0-9]{2}") && !s.equals("RR73");
    }

    public static Cq cq(String text) {
        int i;
        String[] p = Ft8Messages.normalize(text).split("\\s+");
        if (p.length < 2 || !p[0].equals("CQ")) {
            return null;
        }
        int n = i = p.length >= 3 && !Ft8Messages.call(p[1]) ? 2 : 1;
        if (i >= p.length || !Ft8Messages.call(p[i])) {
            return null;
        }
        return new Cq(p[i], i + 1 < p.length && Ft8Messages.grid(p[i + 1]) ? p[i + 1] : "");
    }

    public static boolean relevant(String text, String mine, String peer) {
        String[] p = Ft8Messages.normalize(text).split("\\s+");
        if (p.length < 2) {
            return false;
        }
        return !mine.isEmpty() && (p[0].equals(mine) || p[1].equals(mine)) || !peer.isEmpty() && (p[0].equals(peer) || p[1].equals(peer) || Ft8Messages.cq(text) != null && Ft8Messages.cq((String)text).call.equals(peer));
    }

    public static String report(int db) {
        return String.format(Locale.ROOT, "%s%02d", db < 0 ? "-" : "+", Math.abs(db));
    }

    public static List<String> standard(String my, String dx, String grid, Integer db, boolean rrr) {
        my = Ft8Messages.normalize(my);
        dx = Ft8Messages.normalize(dx);
        grid = Ft8Messages.normalize(grid);
        boolean own = Ft8Messages.call(my);
        boolean pair = own && Ft8Messages.call(dx) && !my.equals(dx);
        boolean g = Ft8Messages.grid(grid);
        boolean measured = db != null && db >= -50 && db <= 49;
        String base = dx + " " + my + " ";
        return List.of(pair && g ? base + grid : "", pair && measured ? base + Ft8Messages.report(db) : "", pair && measured ? base + "R" + Ft8Messages.report(db) : "", pair ? base + (rrr ? "RRR" : "RR73") : "", pair ? base + "73" : "", own && g ? "CQ " + my + " " + grid : "");
    }

    static boolean standardText(String text) {
        String[] p = text.split(" ", -1);
        if (p.length != 3 || !Ft8Messages.call(p[1])) {
            return false;
        }
        if (p[0].equals("CQ")) {
            return Ft8Messages.grid(p[2]);
        }
        return Ft8Messages.call(p[0]) && !p[0].equals(p[1]) && (Ft8Messages.grid(p[2]) || p[2].matches("R?[+-][0-4][0-9]|R?-50|RR73|RRR|73"));
    }

    static String validationError(String text) {
        if (text == null || text.isBlank()) {
            return "\u672a\u6392\u961f\uff1a\u62a5\u6587\u4e3a\u7a7a";
        }
        if (text.length() > 120) {
            return "\u672a\u6392\u961f\uff1a\u62a5\u6587\u8d85\u8fc7 120 \u5b57";
        }
        if (text.chars().anyMatch(Character::isISOControl)) {
            return "\u672a\u6392\u961f\uff1a\u542b\u975e\u6cd5\u5b57\u7b26";
        }
        if (!Ft8Messages.standardText(Ft8Messages.normalize(text))) {
            return "\u672a\u6392\u961f\uff1a\u4e0d\u662f\u6807\u51c6 FT8 \u62a5\u6587";
        }
        return "";
    }

    static long nextSlot(long tick) {
        return (Math.floorDiv(tick, 300) + 1L) * 300L;
    }

    public record Cq(String call, String grid) {
    }
}


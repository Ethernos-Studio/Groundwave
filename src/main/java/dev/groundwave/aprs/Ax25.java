/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.aprs;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class Ax25 {
    public static int crc(byte[] data) {
        return Ax25.crc(data, data.length);
    }

    private static int crc(byte[] data, int length) {
        int v = 65535;
        for (int i = 0; i < length; ++i) {
            v ^= data[i] & 0xFF;
            for (int b = 0; b < 8; ++b) {
                v = v >>> 1 ^ ((v & 1) == 1 ? 33800 : 0);
            }
        }
        return v ^ 0xFFFF;
    }

    private static void writeAddress(ByteArrayOutputStream out, Address a, boolean last) {
        for (int i = 0; i < 6; ++i) {
            out.write((i < a.call.length() ? (int)a.call.charAt(i) : 32) << 1);
        }
        out.write(0x60 | a.ssid << 1 | (a.flag ? 128 : 0) | (last ? 1 : 0));
    }

    public static byte[] body(Frame frame) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Ax25.writeAddress(out, frame.destination, false);
        Ax25.writeAddress(out, frame.source, frame.path.isEmpty());
        for (int i = 0; i < frame.path.size(); ++i) {
            Ax25.writeAddress(out, frame.path.get(i), i == frame.path.size() - 1);
        }
        out.write(3);
        out.write(240);
        out.writeBytes(frame.info);
        int crc = Ax25.crc(out.toByteArray());
        out.write(crc & 0xFF);
        out.write(crc >>> 8);
        return out.toByteArray();
    }

    static boolean[] envelope(byte[] body) {
        boolean[] bits = new boolean[64 + body.length * 10];
        int n = 0;
        int ones = 0;
        for (int j = 0; j < 4; ++j) {
            n = Ax25.flag(bits, n);
        }
        for (byte x : body) {
            for (int b = 0; b < 8; ++b) {
                boolean bit = (x >>> b & 1) != 0;
                bits[n++] = bit;
                if (!bit) {
                    ones = 0;
                    continue;
                }
                if (++ones != 5) continue;
                bits[n++] = false;
                ones = 0;
            }
        }
        for (int j = 0; j < 2; ++j) {
            n = Ax25.flag(bits, n);
        }
        return Arrays.copyOf(bits, n);
    }

    private static int flag(boolean[] a, int n) {
        for (int b = 0; b < 8; ++b) {
            a[n++] = (126 >>> b & 1) != 0;
        }
        return n;
    }

    public static boolean[] encode(Frame f) {
        return Ax25.envelope(Ax25.body(f));
    }

    public static Frame decode(boolean[] bits) {
        int shift = 0;
        int start = -1;
        for (int i = 0; i < bits.length; ++i) {
            Frame f;
            shift = shift >>> 1 | (bits[i] ? 128 : 0);
            if (i < 7 || shift != 126) continue;
            if (start >= 0 && i - 7 > start && (f = Ax25.decodeBody(bits, start, i - 7)) != null) {
                return f;
            }
            start = i + 1;
        }
        return null;
    }

    private static Frame decodeBody(boolean[] bits, int start, int end) {
        if (end - start > 2880) {
            return null;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int n = 0;
        int word = 0;
        int ones = 0;
        for (int i = start; i < end; ++i) {
            boolean b = bits[i];
            if (ones == 5) {
                if (b) {
                    return null;
                }
                ones = 0;
                continue;
            }
            if (b) {
                word |= 1 << n;
                ++ones;
            } else {
                ones = 0;
            }
            if (++n != 8) continue;
            out.write(word);
            n = 0;
            word = 0;
        }
        byte[] body = out.toByteArray();
        int check = body.length - 2;
        if (n != 0 || check < 16 || Ax25.crc(body, check) != (body[check] & 0xFF | (body[check + 1] & 0xFF) << 8)) {
            return null;
        }
        ArrayList<Address> addr = new ArrayList<Address>(4);
        int offset = 0;
        boolean last = false;
        try {
            while (!last && addr.size() < 4 && offset + 7 <= check) {
                byte[] name = new byte[6];
                for (int j = 0; j < 6; ++j) {
                    int x;
                    if (((x = body[offset++] & 0xFF) & 1) != 0) {
                        return null;
                    }
                    name[j] = (byte)(x >>> 1);
                }
                int status = body[offset++] & 0xFF;
                addr.add(new Address(new String(name, StandardCharsets.US_ASCII).stripTrailing(), status >>> 1 & 0xF, (status & 0x80) != 0));
                last = (status & 1) != 0;
            }
            if (!last || addr.size() < 2 || offset + 2 > check || body[offset++] != 3 || (body[offset++] & 0xFF) != 240 || check - offset > 256) {
                return null;
            }
            return new Frame((Address)addr.get(0), (Address)addr.get(1), addr.subList(2, addr.size()), Arrays.copyOfRange(body, offset, check));
        }
        catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private Ax25() {
    }

    public record Address(String call, int ssid, boolean flag) {
        public Address {
            if (call == null || !call.matches("[A-Z0-9]{1,6}") || ssid < 0 || ssid > 15) {
                throw new IllegalArgumentException("AX.25 callsign/SSID");
            }
        }

        public static Address parse(String text) {
            String[] p = text.toUpperCase(Locale.ROOT).split("-", -1);
            if (p.length > 2 || p.length == 2 && !p[1].matches("(?:[0-9]|1[0-5])")) {
                throw new IllegalArgumentException("AX.25 callsign/SSID");
            }
            return new Address(p[0], p.length == 2 ? Integer.parseInt(p[1]) : 0, false);
        }

        @Override
        public String toString() {
            return this.call + (String)(this.ssid == 0 ? "" : "-" + this.ssid);
        }
    }

    public record Frame(Address destination, Address source, List<Address> path, byte[] info) {
        public Frame {
            Objects.requireNonNull(destination);
            Objects.requireNonNull(source);
            path = List.copyOf(path);
            if (path.size() > 2 || info.length > 256) {
                throw new IllegalArgumentException("AX.25 UI frame too long");
            }
            info = (byte[])info.clone();
        }

        public byte[] info() {
            return (byte[])this.info.clone();
        }

        public Frame repeated() {
            ArrayList<Address> next = new ArrayList<Address>(this.path);
            for (int i = 0; i < next.size(); ++i) {
                Address a = next.get(i);
                if (a.flag || !a.call.equals("WIDE1") && !a.call.equals("WIDE2") || a.ssid != 1) continue;
                next.set(i, new Address(a.call, a.ssid, true));
                return new Frame(this.destination, this.source, next, this.info);
            }
            return null;
        }
    }
}

/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.orbit;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class Orbit {
    private final TLE tle;

    public Orbit(String a, String b, int id) {
        if (!Orbit.valid(a, '1', id) || !Orbit.valid(b, '2', id)) {
            throw new IllegalArgumentException("Bad TLE checksum/id");
        }
        this.tle = new TLE(a, b);
        if (this.tle.getEpoch() == null || this.tle.getParseErrors() != null || !Double.isFinite(this.tle.getN()) || this.tle.getN() < 0.05 || this.tle.getN() > 20.0) {
            throw new IllegalArgumentException("Bad TLE elements");
        }
    }

    public static Orbit omm(int id, Instant time, double motion, double eccentricity, double inclination, double node, double perigee, double anomaly, double bstar, double ndot, double nddot) {
        for (double v : new double[]{motion, eccentricity, inclination, node, perigee, anomaly, bstar, ndot, nddot}) {
            if (Double.isFinite(v)) continue;
            throw new IllegalArgumentException("Nonfinite OMM");
        }
        if (motion < 0.05 || motion > 20.0 || eccentricity < 0.0 || eccentricity >= 1.0 || inclination < 0.0 || inclination > 180.0) {
            throw new IllegalArgumentException("Invalid OMM elements");
        }
        TLE t = new TLE();
        t.rec = new ElsetRec();
        t.objectID = Integer.toString(id);
        t.epoch = Date.from(time);
        OffsetDateTime utc = time.atOffset(ZoneOffset.UTC);
        t.rec.epochyr = utc.getYear() % 100;
        t.rec.epochdays = (double)utc.getDayOfYear() + (double)utc.toLocalTime().toNanoOfDay() / 8.64E13;
        double[] jd = SGP4.jday(utc.getYear(), utc.getMonthValue(), utc.getDayOfMonth(), utc.getHour(), utc.getMinute(), (double)utc.getSecond() + (double)utc.getNano() / 1.0E9);
        t.rec.jdsatepoch = jd[0];
        t.rec.jdsatepochF = jd[1];
        t.n = motion;
        t.ecc = eccentricity;
        t.incDeg = inclination;
        t.raanDeg = node;
        t.argpDeg = perigee;
        t.maDeg = anomaly;
        t.bstar = bstar;
        t.ndot = ndot;
        t.nddot = nddot;
        t.setValsToRec();
        return new Orbit(t);
    }

    private Orbit(TLE tle) {
        this.tle = tle;
    }

    private static boolean valid(String s, char line, int id) {
        if (s.length() != 69 || s.charAt(0) != line || !s.substring(2, 7).equals(String.format(Locale.ROOT, "%05d", id)) || !Character.isDigit(s.charAt(68))) {
            return false;
        }
        int n = 0;
        for (int i = 0; i < 68; ++i) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') {
                n += c - 48;
                continue;
            }
            if (c != '-') continue;
            ++n;
        }
        return n % 10 == s.charAt(68) - 48;
    }

    public long epoch() {
        return this.tle.getEpoch().toInstant().getEpochSecond();
    }

    public boolean fresh(long utc) {
        return utc - this.epoch() <= 604800L && this.epoch() - utc <= 86400L;
    }

    public synchronized double[] km(long utc) {
        return this.position((double)(utc * 1000L - this.tle.getEpoch().getTime()) / 60000.0);
    }

    public synchronized double[] position(double minutesAfterEpoch) {
        double[][] rv = this.tle.getRV(minutesAfterEpoch);
        double[] v = rv[0];
        if (!(this.tle.getSgp4Error() == 0 && Double.isFinite(v[0]) && Double.isFinite(v[1]) && Double.isFinite(v[2]))) {
            return null;
        }
        return v;
    }

    public boolean sunlight(long utc) {
        double[] r = this.km(utc);
        if (r == null) {
            return false;
        }
        double d = (double)utc / 86400.0 + 2440587.5 - 2451545.0;
        double g = Math.toRadians((357.528 + 0.9856003 * d) % 360.0);
        double lambda = Math.toRadians((280.46 + 0.9856474 * d + 1.915 * Math.sin(g) + 0.02 * Math.sin(2.0 * g)) % 360.0);
        double ob = Math.toRadians(23.439 - 4.0E-7 * d);
        double projection = r[0] * Math.cos(lambda) + r[1] * Math.cos(ob) * Math.sin(lambda) + r[2] * Math.sin(ob) * Math.sin(lambda);
        return projection > 0.0 || Math.sqrt(Math.max(0.0, r[0] * r[0] + r[1] * r[1] + r[2] * r[2] - projection * projection)) > 6378.137;
    }

    public Look look(long utc, Observer o) {
        double[] r = this.km(utc);
        if (r == null) {
            return null;
        }
        double t = ((double)utc / 86400.0 + 2440587.5 - 2451545.0) / 36525.0;
        double g = Math.toRadians((280.46061837 + 360.98564736629 * ((double)utc / 86400.0 + 2440587.5 - 2451545.0) + 3.87933E-4 * t * t - t * t * t / 3.871E7) % 360.0);
        double phi = Math.toRadians(o.lat);
        double lam = Math.toRadians(o.lon);
        double s = Math.sin(phi);
        double c = Math.cos(phi);
        double sl = Math.sin(lam);
        double cl = Math.cos(lam);
        double e2 = 0.00669437999014;
        double n = 6378.137 / Math.sqrt(1.0 - e2 * s * s);
        double x = Math.cos(g) * r[0] + Math.sin(g) * r[1] - (n + o.km) * c * cl;
        double y = -Math.sin(g) * r[0] + Math.cos(g) * r[1] - (n + o.km) * c * sl;
        double z = r[2] - (n * (1.0 - e2) + o.km) * s;
        double e = -sl * x + cl * y;
        double north = -s * cl * x - s * sl * y + c * z;
        double up = c * cl * x + c * sl * y + s * z;
        return new Look((Math.toDegrees(Math.atan2(e, north)) + 360.0) % 360.0, Math.toDegrees(Math.atan2(up, Math.hypot(e, north))), Math.hypot(Math.hypot(e, north), up));
    }

    double el(long t, Observer o) {
        Look l = this.look(t, o);
        return l == null ? -90.0 : l.el;
    }

    private long crossing(long a, long b, Observer p, boolean rise) {
        while (b - a > 1L) {
            long m = (a + b) / 2L;
            if (this.el(m, p) > 0.0 == rise) {
                b = m;
                continue;
            }
            a = m;
        }
        return b;
    }

    public List<Pass> passes(long now, Observer p) {
        ArrayList<Pass> out = new ArrayList<Pass>();
        int step = 20;
        long prev = now;
        long rise = 0L;
        if (this.el(now, p) > 0.0) {
            long before = now;
            while (now - before < 7200L && this.el(before, p) > 0.0) {
                before -= 20L;
            }
            rise = this.crossing(before, now, p, true);
        }
        for (long u = now + 20L; u < now + 2592000L && out.size() < 30; u += 20L) {
            if (this.el(u, p) > 0.0) {
                if (rise == 0L) {
                    rise = this.crossing(prev, u, p, true);
                }
            } else if (rise != 0L) {
                long set = this.crossing(prev, u, p, false);
                long l = rise;
                long h = set;
                while (h - l > 4L) {
                    long a = l + (h - l) / 3L;
                    long b = h - (h - l) / 3L;
                    if (this.el(a, p) < this.el(b, p)) {
                        l = a;
                        continue;
                    }
                    h = b;
                }
                long peak = l;
                double max = this.el(l, p);
                for (long k = l + 1L; k <= h; ++k) {
                    double v = this.el(k, p);
                    if (!(v > max)) continue;
                    max = v;
                    peak = k;
                }
                out.add(new Pass(rise, peak, set, max));
                rise = 0L;
            }
            prev = u;
        }
        return List.copyOf(out);
    }

    public record Observer(double lat, double lon, double km) {
    }

    public record Look(double az, double el, double range) {
    }

    public record Pass(long rise, long peak, long set, double max) {
    }
}


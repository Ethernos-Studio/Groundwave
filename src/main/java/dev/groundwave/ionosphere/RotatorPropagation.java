/*
 * Recovered by CFR decompilation from the corresponding HamRadio 3.1/3.2 JAR.
 * Treat as recovered source: do not change logic here without a golden
 * regression test and an upstream-source comparison.
 */
package dev.groundwave.ionosphere;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import dev.groundwave.rf.RadioPhysics;


public final class RotatorPropagation {
    public static final double R = 6371000.0;
    private static final SpaceWeather.Region[] RETURN_LAYERS = new SpaceWeather.Region[]{SpaceWeather.Region.E, SpaceWeather.Region.F1, SpaceWeather.Region.F2};

    RotatorPropagation() {
    }

    public static Sky solve(double mhz, double metres, boolean day, boolean active) {
        return RotatorPropagation.solve(mhz, metres, new SpaceWeather.Conditions(day ? 1.0 : 0.0, (day ? 245000 : 315000) + (active ? 20000 : 0), (day ? 7.5 : 3.6) * (active ? 1.38 : 1.0), day ? 8.0 : 2.0, 0.0, ""));
    }

    public static Sky solve(double mhz, double metres, SpaceWeather.Conditions weather) {
        return RotatorPropagation.paths(mhz, metres, weather).stream().min(Comparator.comparingDouble(Sky::loss)).orElse(null);
    }

    public static List<Sky> paths(double mhz, double metres, SpaceWeather.Conditions weather) {
        if (mhz <= 0.0 || mhz > 30.0) {
            return List.of();
        }
        ArrayList<Sky> result = new ArrayList<Sky>(3);
        for (SpaceWeather.Region region : RETURN_LAYERS) {
            Landing first;
            Sky sky = RotatorPropagation.solveLayer(mhz, metres, weather.layer(region), weather.layer(SpaceWeather.Region.D).absorption(), 38.0);
            if (sky == null || (first = RotatorPropagation.firstReturn(mhz, sky.el(), weather)) == null || first.region() != region) continue;
            result.add(sky);
        }
        return result;
    }

    public static Sky sporadicE(double mhz, double metres, SpaceWeather.Conditions weather) {
        if (mhz < 50.0 || mhz > 54.0 || weather.sporadicE() < 0.25) {
            return null;
        }
        return RotatorPropagation.solveLayer(mhz, metres, new SpaceWeather.Layer(SpaceWeather.Region.E, 110000.0, 2.0 + 16.0 * weather.sporadicE(), 0.0, 28000.0), weather.layer(SpaceWeather.Region.D).absorption(), 65.0);
    }

    private static Sky solveLayer(double mhz, double metres, SpaceWeather.Layer layer, double verticalAbsorption, double cap) {
        double u;
        if (mhz <= 0.0 || mhz > cap || layer.criticalMHz() <= 0.0 || metres < 10.0 || metres > 4300000.0) {
            return null;
        }
        double g = metres / 1.2742E7;
        double r = 6371000.0 + layer.height();
        double v = r * Math.cos(g) - 6371000.0;
        double el = Math.atan2(v, u = r * Math.sin(g));
        if (el < 0.0) {
            return null;
        }
        double length = Math.hypot(u, v);
        double incidence = (r - 6371000.0 * Math.cos(g)) / length;
        double muf = Math.min(cap, layer.criticalMHz() / incidence);
        if (mhz > muf) {
            return null;
        }
        double absorption = verticalAbsorption * Math.pow(4.4 / mhz, 1.45) * (1.0 + 1.6 * (1.0 - Math.sin(el)));
        return new Sky(Math.toDegrees(el), RadioPhysics.freeSpace(mhz, 2.0 * length) + 12.0 + absorption + 9.0 * Math.pow(mhz / muf, 3.0), muf, layer.height(), layer.region());
    }

    public static double landing(double mhz, double el, boolean day, boolean active) {
        return RotatorPropagation.landing(mhz, el, new SpaceWeather.Conditions(day ? 1.0 : 0.0, (day ? 245000 : 315000) + (active ? 20000 : 0), (day ? 7.5 : 3.6) * (active ? 1.38 : 1.0), day ? 8.0 : 2.0, 0.0, ""));
    }

    public static double landing(double mhz, double el, SpaceWeather.Conditions weather) {
        Landing path = RotatorPropagation.firstReturn(mhz, el, weather);
        return path == null ? -1.0 : path.distance();
    }

    public static Landing firstReturn(double mhz, double el, SpaceWeather.Conditions weather) {
        if (mhz <= 0.0 || mhz > 30.0 || el < 0.0 || el > 90.0) {
            return null;
        }
        double a = Math.toRadians(el);
        for (SpaceWeather.Region region : RETURN_LAYERS) {
            SpaceWeather.Layer layer = weather.layer(region);
            if (layer.criticalMHz() <= 0.0) continue;
            double r = 6371000.0 + layer.height();
            double intersection = Math.sqrt(r * r - 4.0589641E13 * Math.cos(a) * Math.cos(a));
            double muf = Math.min(38.0, layer.criticalMHz() * r / intersection);
            if (mhz > muf + 1.0E-8) continue;
            double t = intersection - 6371000.0 * Math.sin(a);
            double range = 1.2742E7 * Math.atan2(t * Math.cos(a), 6371000.0 + t * Math.sin(a));
            if (range <= 4300000.0) {
                return new Landing(range < 10.0 ? 0.0 : range, layer.height(), region);
            }
            return null;
        }
        return null;
    }

    public static double groundLoss(double mhz, double metres, boolean water) {
        double km = Math.max(0.0, metres) / 1000.0;
        return RadioPhysics.freeSpace(mhz, metres) + (double)(water ? 6 : 14) + (double)(water ? 5 : 17) * Math.log10(1.0 + km * Math.sqrt(mhz) / (double)(water ? 85 : 14));
    }

    public static double focus(double cosine) {
        return 10.0 * Math.log10(4.0E-4 + 0.9996 * Math.pow(Math.max(0.0, cosine), 10.0));
    }

    public record Sky(double el, double loss, double muf, double virtualHeight, SpaceWeather.Region region) {
    }

    public record Landing(double distance, double height, SpaceWeather.Region region) {
    }
}


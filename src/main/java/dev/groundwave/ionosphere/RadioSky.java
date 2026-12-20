package dev.groundwave.ionosphere;

import java.util.ArrayList;
import java.util.List;
import dev.groundwave.rf.RadioPhysics;
import dev.groundwave.space.Vector3;

public final class RadioSky {
    private static final double R = 6371000.0;
    private static final SpaceWeather.Region[] RETURN = new SpaceWeather.Region[]{SpaceWeather.Region.E, SpaceWeather.Region.F1, SpaceWeather.Region.F2};

    public static Landing landing(Ionosphere.Field f, double mhz, Vector3 from, Vector3 direction) {
        if (mhz <= 0.0 || mhz > 30.0 || direction.y() < 0.0) {
            return null;
        }
        double el = Math.atan2(direction.y(), Math.hypot(direction.x(), direction.z()));
        Vector3 axis = new Vector3(direction.x(), 0.0, direction.z()).normalize();
        for (SpaceWeather.Region region : RETURN) {
            Ionosphere.Column col = f.at(f.at(from.x(), from.z()));
            double range = 0.0;
            for (int i = 0; i < 3; ++i) {
                Ionosphere.Peak peak = col.peak(region);
                double radius = 6371000.0 + peak.height();
                double t = Math.sqrt(radius * radius - Math.pow(6371000.0 * Math.cos(el), 2.0)) - 6371000.0 * Math.sin(el);
                range = 1.2742E7 * Math.atan2(t * Math.cos(el), 6371000.0 + t * Math.sin(el));
                Vector3 middle = from.add(axis.scale(range / (2.0 * f.scale())));
                col = f.at(f.at(middle.x(), middle.z()));
            }
            if (!(range <= 4300000.0) || RadioSky.firstLayer(col, mhz, el) != region) continue;
            return new Landing(range < 10.0 ? 0.0 : range, col.peak(region).height());
        }
        return null;
    }

    public static double horizonLoss(double range, double firstHeight, double secondHeight) {
        double horizon = Math.sqrt(1.2742E7 * Math.max(1.0, firstHeight)) + Math.sqrt(1.2742E7 * Math.max(1.0, secondHeight));
        double excess = Math.max(0.0, range - horizon);
        return Math.min(90.0, 30.0 * Math.log10(1.0 + excess / 6000.0));
    }

    public static List<Hop> hops(Ionosphere.Field f, double mhz, Vector3 a, Vector3 b, Surface surface) {
        if (mhz < 1.0 || mhz > 30.0) {
            return List.of();
        }
        double distance = Math.hypot(b.x() - a.x(), b.z() - a.z()) * f.scale();
        if (distance < 15.0 || distance > 1.29E7) {
            return List.of();
        }
        ArrayList<Hop> result = new ArrayList<Hop>(3);
        for (int n = 1; n <= 3; ++n) {
            int i;
            double span = distance / (double)n;
            if (span < 15.0 || span > 4300000.0) continue;
            ArrayList<List<Arc>> legs = new ArrayList<List<Arc>>(n);
            ArrayList<Vector3> ground = new ArrayList<Vector3>(n + 1);
            ground.add(a);
            double reflection = 0.0;
            for (i = 1; i < n; ++i) {
                Vector3 bounce = surface.bounce(a.lerp(b, (double)i / (double)n));
                double loss = surface.reflect(bounce);
                if (!Double.isFinite(loss)) {
                    reflection = loss;
                    break;
                }
                ground.add(bounce);
            }
            if (!Double.isFinite(reflection)) continue;
            ground.add(b);
            for (i = 0; i < n; ++i) {
                Vector3 p = (Vector3)ground.get(i);
                Vector3 q = (Vector3)ground.get(i + 1);
                Vector3 mid = p.lerp(q, 0.5);
                Ionosphere.Column center = f.at(f.at(mid.x(), mid.z()));
                int samples = SkyAbsorption.samplesPerSide(n);
                ArrayList<Arc> options = new ArrayList<Arc>(3);
                double referenceLoss = Double.NaN;
                double referenceElevation = 0.0;
                for (SpaceWeather.Region region : RETURN) {
                    Ionosphere.Peak peak = center.peak(region);
                    Arc arc = RadioSky.arc(region, span, peak.height(), Ionosphere.frequency(center.bandElectrons(region, peak.height())), mhz);
                    if (arc == null || RadioSky.firstLayer(center, mhz, arc.elevation) != region) continue;
                    if (!Double.isFinite(referenceLoss)) {
                        referenceLoss = SkyAbsorption.integrate(mhz, arc.elevation, samples, (index, ray) -> RadioSky.columnAlong(f, p, mid, arc, ray)) + SkyAbsorption.integrate(mhz, arc.elevation, samples, (index, ray) -> RadioSky.columnAlong(f, q, mid, arc, ray));
                        referenceElevation = arc.elevation;
                    }
                    double d = referenceLoss * SkyAbsorption.shellLength(arc.elevation) / SkyAbsorption.shellLength(referenceElevation);
                    options.add(new Arc(region, arc.height, arc.elevation, arc.length, arc.excess + d));
                }
                if (options.isEmpty()) break;
                legs.add(options);
            }
            if (legs.size() != n) continue;
            RadioSky.combine(mhz, ground, legs, 0, new ArrayList<Arc>(), reflection, surface, result);
        }
        return List.copyOf(result);
    }

    private static void combine(double mhz, List<Vector3> ground, List<List<Arc>> legs, int i, List<Arc> arcs, double reflection, Surface surface, List<Hop> output) {
        if (i < legs.size()) {
            for (Arc arc : legs.get(i)) {
                arcs.add(arc);
                RadioSky.combine(mhz, ground, legs, i + 1, arcs, reflection, surface, output);
                arcs.removeLast();
            }
            return;
        }
        double length = 0.0;
        double extra = reflection;
        ArrayList<Vector3> points = new ArrayList<Vector3>(arcs.size() * 2 - 1);
        for (int j = 0; j < arcs.size(); ++j) {
            Vector3 a = ground.get(j);
            Vector3 b = ground.get(j + 1);
            Arc arc = arcs.get(j);
            double rise = Math.tan(arc.elevation) * Math.hypot(b.x() - a.x(), b.z() - a.z()) * 0.5;
            double obstruction = RadioSky.groundOcclusion(a, b, arc.elevation, surface) + RadioSky.groundOcclusion(b, a, arc.elevation, surface);
            if (obstruction >= 25.0) {
                return;
            }
            Vector3 top = a.lerp(b, 0.5).add(0.0, Math.min(160.0, rise), 0.0);
            if (j > 0) {
                double bounce = surface.reflect(a, (arcs.get((int)(j - 1)).elevation + arc.elevation) * 0.5, mhz);
                if (!Double.isFinite(bounce)) {
                    return;
                }
                extra += bounce;
                points.add(a);
            }
            points.add(top);
            length += arc.length;
            extra += arc.excess + obstruction;
        }
        output.add(new Hop(arcs.size(), RadioPhysics.freeSpace(mhz, length) + extra, arcs.getFirst().elevation, arcs.getLast().elevation, List.copyOf(points)));
    }

    private static double groundOcclusion(Vector3 a, Vector3 b, double elevation, Surface surface) {
        Vector3 horizontal = new Vector3(b.x() - a.x(), 0.0, b.z() - a.z());
        double run = Math.min(96.0, horizontal.length() * 0.5);
        return surface.obstruction(a, a.add(horizontal.normalize().scale(run)).add(0.0, Math.min(768.0, run * Math.tan(elevation)), 0.0));
    }

    private static Ionosphere.Column columnAlong(Ionosphere.Field f, Vector3 ground, Vector3 middle, Arc arc, double ray) {
        double sin = Math.sin(arc.elevation);
        double cos = Math.cos(arc.elevation);
        double end = arc.length * 0.5;
        double along = Math.atan2(ray * cos, 6371000.0 + ray * sin) / Math.atan2(end * cos, 6371000.0 + end * sin);
        Vector3 p = ground.lerp(middle, Math.clamp(along, 0.0, 1.0));
        return f.at(f.at(p.x(), p.z()));
    }

    private static Arc arc(SpaceWeather.Region r, double range, double height, double critical, double mhz) {
        if (critical <= 0.0) {
            return null;
        }
        double radius = 6371000.0 + height;
        double angle = range / 1.2742E7;
        double up = radius * Math.cos(angle) - 6371000.0;
        double run = radius * Math.sin(angle);
        if (up <= 0.0) {
            return null;
        }
        double half = Math.hypot(run, up);
        double elevation = Math.atan2(up, run);
        double muf = Math.min(38.0, critical * half / (radius - 6371000.0 * Math.cos(angle)));
        if (mhz > muf) {
            return null;
        }
        double extra = 12.0 + SkyAbsorption.turning(mhz / muf);
        return new Arc(r, height, elevation, 2.0 * half, extra);
    }

    private static SpaceWeather.Region firstLayer(Ionosphere.Column col, double mhz, double el) {
        for (SpaceWeather.Region region : RETURN) {
            Ionosphere.Peak p = col.peak(region);
            double radius = 6371000.0 + p.height();
            double muf = Ionosphere.frequency(col.bandElectrons(region, p.height())) * radius / Math.sqrt(radius * radius - Math.pow(6371000.0 * Math.cos(el), 2.0));
            if (!(mhz <= Math.min(38.0, muf) + 1.0E-8)) continue;
            return region;
        }
        return null;
    }

    public static Vector3 ray(Vector3 from, Vector3 toward, double elevation) {
        Vector3 flat = new Vector3(toward.x() - from.x(), 0.0, toward.z() - from.z()).normalize();
        return flat.scale(Math.cos(elevation)).add(0.0, Math.sin(elevation), 0.0);
    }

    public static Path scatter(Ionosphere.Field f, double mhz, Vector3 a, Vector3 b, Surface surface) {
        double altitude;
        if (mhz < 15.0 || mhz > 54.0) {
            return null;
        }
        double distance = Math.hypot(b.x() - a.x(), b.z() - a.z()) * f.scale();
        if (distance < 165000.0 || distance > 2300000.0) {
            return null;
        }
        Vector3 center = a.lerp(b, 0.5);
        Vector3 diffuse = new Vector3(b.z() - a.z(), 0.0, a.x() - b.x()).normalize();
        SpaceWeather.Conditions weather = f.at(f.at(center.x(), center.z())).weather();
        double phase = (double)f.clock() * 0.002 + center.x() * f.scale() / 270000.0 + center.z() * f.scale() / 180000.0;
        double activity = Math.max(0.0, Math.sin(phase)) * 0.5 + weather.sporadicE() * 0.36 + Ionosphere.disturbanceEnvelope(f.clock()) * 0.34;
        if (activity < 0.32) {
            return null;
        }
        center = center.add(diffuse.scale(70000.0 / f.scale() * Math.sin(phase * 0.51)));
        Ionosphere.Column c = f.at(f.at(center.x(), center.z()));
        double density = c.electrons(altitude = c.e().height() + 6500.0 * Math.sin(phase * 0.83));
        if (density < 5.0E8) {
            return null;
        }
        double contrast = Math.abs(c.contrast()) + 0.25 * activity;
        double extra = 27.0 + 18.0 * Math.log10(mhz / 20.0) - 10.0 * Math.log10(Math.max(0.008, Math.min(1.0, density / 1.2E11) * contrast));
        return RadioSky.scatteringPath("scatter", mhz, a, b, center, altitude, f.scale(), extra, surface, 0L, Long.MAX_VALUE);
    }

    public static Path meteor(double mhz, Vector3 a, Vector3 b, double scale, Meteors.Trail trail, long clock, Surface surface) {
        double strength = trail.strength(clock);
        if (!(!(strength < 0.006) && (mhz >= 50.0 && mhz <= 54.0 || mhz >= 144.0 && mhz <= 148.0))) {
            return null;
        }
        double distance = Math.hypot(b.x() - a.x(), b.z() - a.z()) * scale;
        if (distance < 120000.0 || distance > 2400000.0) {
            return null;
        }
        Vector3 vector = trail.lower().subtract(trail.upper()).normalize();
        Vector3 end = trail.depositedEnd(clock);
        Path best = null;
        for (int i = 0; i < 5; ++i) {
            double extra;
            Path p;
            Vector3 spot = trail.upper().lerp(end, (double)i * 0.25);
            Vector3 center = new Vector3(spot.x() / scale, 0.0, spot.z() / scale);
            Vector3 first = RadioSky.toScatter(a, center, spot.y(), scale);
            Vector3 last = RadioSky.toScatter(b, center, spot.y(), scale);
            if (first.y() <= 0.0 || last.y() <= 0.0) continue;
            double specular = Math.abs(vector.dot(first.normalize().add(last.normalize()).normalize()));
            double skew = Math.abs(first.length() - last.length()) / (first.length() + last.length());
            if (specular > 0.35 || skew > 0.72 || (p = RadioSky.scatteringPath("meteor", mhz, a, b, center, spot.y(), scale, extra = 13.0 + 18.0 * Math.log10(mhz / 50.0) - 10.0 * Math.log10(strength) + 48.0 * specular * specular + 9.0 * skew, surface, trail.id(), RadioSky.expiry(trail, clock))) == null || best != null && !(p.loss < best.loss)) continue;
            best = p;
        }
        return best;
    }

    private static long expiry(Meteors.Trail trail, long clock) {
        long end;
        for (end = trail.starts() + (long)trail.life(); end > clock + 1L && trail.strength(end - 1L) < 0.006; --end) {
        }
        return end;
    }

    public static Vector3 toScatter(Vector3 station, Vector3 center, double altitude, double scale) {
        double x = (center.x() - station.x()) * scale;
        double z = (center.z() - station.z()) * scale;
        double d = Math.hypot(x, z);
        double ang = d / 6371000.0;
        double run = (6371000.0 + altitude) * Math.sin(ang);
        double rise = (6371000.0 + altitude) * Math.cos(ang) - 6371000.0 - (station.y() - 64.0);
        return d < 0.01 ? new Vector3(0.0, rise, 0.0) : new Vector3(x * run / d, rise, z * run / d);
    }

    private static Path scatteringPath(String kind, double mhz, Vector3 a, Vector3 b, Vector3 center, double altitude, double scale, double extra, Surface surface, long id, long expiry) {
        Vector3 rx;
        Vector3 first = RadioSky.toScatter(a, center, altitude, scale);
        Vector3 last = RadioSky.toScatter(b, center, altitude, scale);
        if (first.y() <= 0.0 || last.y() <= 0.0) {
            return null;
        }
        Vector3 tx = first.normalize();
        double angle = tx.dot(rx = last.normalize());
        if (angle > 0.72) {
            return null;
        }
        double blocked = surface.obstruction(a, a.add(tx.scale(80.0))) + surface.obstruction(b, b.add(rx.scale(80.0)));
        if (blocked >= 25.0) {
            return null;
        }
        double loss = RadioPhysics.freeSpace(mhz, first.length() + last.length()) + extra + blocked;
        Vector3 point = new Vector3(center.x(), (a.y() + b.y()) / 2.0 + Math.min(160.0, altitude / (scale * 30.0)), center.z());
        return new Path(kind, 0, loss, tx, rx, List.of(point), id, expiry);
    }

    private RadioSky() {
    }

    public record Landing(double distance, double height) {
    }

    public static interface Surface {
        public double reflect(Vector3 var1);

        default public double reflect(Vector3 at, double elevation, double mhz) {
            return this.reflect(at);
        }

        public double obstruction(Vector3 var1, Vector3 var2);

        default public Vector3 bounce(Vector3 at) {
            return at;
        }
    }

    public record Arc(SpaceWeather.Region region, double height, double elevation, double length, double excess) {
    }

    public record Hop(int number, double loss, double txEl, double rxEl, List<Vector3> peaks) {
    }

    public record Path(String kind, int hops, double loss, Vector3 tx, Vector3 rx, List<Vector3> points, long event, long expiry) {
    }
}


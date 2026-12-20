package dev.groundwave.ionosphere;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import dev.groundwave.space.Vector3;

public final class Meteors {
    public static boolean shower(long day) {
        long cycle = Math.floorDiv(day, 13);
        return Math.floorMod(day, 13) == 4 + Math.floorMod(Meteors.mix(cycle), 5);
    }

    public static boolean showerNight(long clock) {
        long tick = Math.floorMod(clock, 24000);
        return tick >= 13000L && tick < 23100L && Meteors.shower(Math.floorDiv(clock, 24000));
    }

    public static List<Trail> schedule(long seed, long day) {
        boolean shower = Meteors.shower(day);
        SplittableRandom r = new SplittableRandom(Meteors.mix(seed + day * -7046029254386353131L));
        int number = shower ? r.nextInt(18, 27) : r.nextInt(3, 6);
        double radiant = r.nextDouble(Math.PI * 2);
        ArrayList<Trail> events = new ArrayList<Trail>(number);
        for (int i = 0; i < number; ++i) {
            long starts = day * 24000L + 13200L + ((long)i * 9300L + (long)r.nextInt(7200)) / (long)number;
            double bearing = r.nextDouble(Math.PI * 2);
            double range = Math.sqrt(r.nextDouble()) * 620000.0;
            double x = Math.sin(bearing) * range;
            double z = -Math.cos(bearing) * range;
            double az = shower ? radiant + r.nextDouble(-0.13, 0.13) : r.nextDouble(Math.PI * 2);
            double y = r.nextDouble(90000.0, 102000.0);
            double drop = r.nextDouble(9000.0, 20000.0);
            double run = r.nextDouble(13000.0, 43000.0);
            Vector3 end = new Vector3(x, y, z);
            Vector3 start = end.add(-Math.sin(az) * run, drop, Math.cos(az) * run);
            events.add(new Trail(Meteors.mix(seed ^ starts ^ (long)i << 44), starts, r.nextInt(9, 21), r.nextInt(65, 240), shower, start, end, r.nextDouble(0.48, 1.0)));
        }
        return List.copyOf(events);
    }

    private static long mix(long v) {
        v = (v ^ v >>> 30) * -4658895280553007687L;
        v = (v ^ v >>> 27) * -7723592293110705685L;
        return v ^ v >>> 31;
    }

    private Meteors() {
    }

    public record Trail(long id, long starts, int flashTicks, int life, boolean shower, Vector3 upper, Vector3 lower, double intensity) {
        public double age(long clock) {
            return clock - this.starts;
        }

        public boolean alive(long clock) {
            return clock >= this.starts && clock - this.starts < (long)this.life;
        }

        public double radius(long clock) {
            return 95.0 + 22.0 * Math.sqrt(Math.max(0.0, this.age(clock) - (double)this.flashTicks) * 0.05);
        }

        public double strength(long clock) {
            if (!this.alive(clock)) {
                return 0.0;
            }
            double t = this.age(clock) / (double)this.life;
            return this.intensity * Math.pow(1.0 - t, 2.0) * Math.pow(95.0 / this.radius(clock), 2.0);
        }

        public Vector3 depositedEnd(long clock) {
            return this.upper.lerp(this.lower, Math.clamp((this.age(clock) + 1.0) / (double)this.flashTicks, 0.0, 1.0));
        }
    }
}


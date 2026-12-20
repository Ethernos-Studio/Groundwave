package dev.groundwave.space;

/** Mutable deterministic simulation clock for one virtual world (20 ticks/s). */
public final class WorldClock {
	private long ticks;

	public WorldClock(long initialTicks) {
		this.ticks = Math.max(0L, initialTicks);
	}

	public long ticks() {
		return ticks;
	}

	public long day() {
		return Math.floorDiv(ticks, 24000L);
	}

	public long timeOfDay() {
		return Math.floorMod(ticks, 24000L);
	}

	public boolean daylight() {
		return timeOfDay() < 12000L;
	}

	/** Sine-shaped solar elevation proxy in [0,1] used by the HamRadio weather clock. */
	public double sunlight() {
		return Math.clamp(Math.sin(timeOfDay() * (Math.PI * 2.0) / 24000.0), 0.0, 1.0);
	}

	public void advance() {
		advance(1L);
	}

	public void advance(long deltaTicks) {
		this.ticks = Math.max(0L, ticks + deltaTicks);
	}

	public void setTicks(long value) {
		this.ticks = Math.max(0L, value);
	}
}

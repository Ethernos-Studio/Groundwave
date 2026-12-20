package dev.groundwave.event;

import dev.groundwave.station.VirtualStation;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Ordered control-event log for one BandShard. Audio frames are part of the
 * station snapshot so a replay can reproduce every server-decoded sample;
 * the deterministic world clock and noise seed complete the reproduction key.
 */
public final class EventLog {
	private final List<Event> events = new ArrayList<>();

	public void record(long tick, Type type, VirtualStation station) {
		events.add(new Event(tick, type, station));
	}

	public void recordRemoval(long tick, UUID stationId) {
		events.add(new Event(tick, Type.REMOVE, new VirtualStation(stationId, "", new dev.groundwave.space.Vector3(0, 0, 0),
			1L, 1.0, false, new double[0])));
	}

	public List<Event> events() {
		return List.copyOf(events);
	}

	public enum Type {
		PUT, REMOVE
	}

	public record Event(long tick, Type type, VirtualStation station) {
	}
}

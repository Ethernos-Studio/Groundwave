package dev.groundwave.station;

import dev.groundwave.space.Vector3;
import java.util.UUID;

/**
 * One client-facing station in a band shard. Audio is the current microphone
 * frame (as supplied by the client); modulation, propagation and mixing happen
 * on the server side.
 */
public record VirtualStation(UUID id, String callsign, Vector3 position, long frequencyHz,
		double transmitPowerWatts, double txGainDbi, double rxGainDbi, boolean transmitting,
		double[] audio, double weather, double thunder, Modulation mode, boolean receiving) {
	public VirtualStation {
		if (id == null || callsign == null || position == null || !(frequencyHz > 0.0)
			|| !(transmitPowerWatts > 0.0)) {
			throw new IllegalArgumentException("invalid virtual station");
		}
		audio = audio == null ? new double[0] : audio.clone();
		mode = mode == null ? Modulation.FM : mode;
	}

	public VirtualStation(UUID id, String callsign, Vector3 position, long frequencyHz,
			double transmitPowerWatts, boolean transmitting, double[] audio) {
		this(id, callsign, position, frequencyHz, transmitPowerWatts, 0.0, 0.0, transmitting, audio, 0.0, 0.0,
			Modulation.FM, true);
	}

	public VirtualStation(UUID id, String callsign, Vector3 position, long frequencyHz,
			double transmitPowerWatts, boolean transmitting, double[] audio, Modulation mode) {
		this(id, callsign, position, frequencyHz, transmitPowerWatts, 0.0, 0.0, transmitting, audio, 0.0, 0.0,
			mode, true);
	}

	public VirtualStation(UUID id, String callsign, Vector3 position, long frequencyHz,
			double transmitPowerWatts, double txGainDbi, double rxGainDbi, boolean transmitting,
			double[] audio, double weather, double thunder, Modulation mode) {
		this(id, callsign, position, frequencyHz, transmitPowerWatts, txGainDbi, rxGainDbi, transmitting,
			audio, weather, thunder, mode, true);
	}
}

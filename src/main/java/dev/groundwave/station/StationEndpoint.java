package dev.groundwave.station;

import dev.groundwave.space.Vector3;
import java.util.UUID;

/**
 * A station published to the cross-mod RadioBus. {@code source} is an adapter
 * namespace such as "skyfield" or "hamradio"; the physics and audio mix do not
 * depend on it.
 */
public record StationEndpoint(UUID id, String source, String callsign, Vector3 position,
		long frequencyHz, Modulation mode, double txPowerWatts, double txGainDbi, double rxGainDbi,
		boolean transmitting, double[] audio, double weather, double thunder, boolean receiving) {
	public StationEndpoint {
		if (id == null || source == null || source.isBlank() || callsign == null || position == null
			|| !(frequencyHz > 0.0) || !(txPowerWatts > 0.0) || mode == null) {
			throw new IllegalArgumentException("invalid station endpoint");
		}
		audio = audio == null ? new double[0] : audio.clone();
	}

	public VirtualStation toVirtualStation() {
		return new VirtualStation(id, callsign, position, frequencyHz, txPowerWatts, txGainDbi, rxGainDbi,
			transmitting, audio, weather, thunder, mode, receiving);
	}

	public StationEndpoint(UUID id, String source, String callsign, Vector3 position,
			long frequencyHz, Modulation mode, double txPowerWatts, double txGainDbi, double rxGainDbi,
			boolean transmitting, double[] audio, double weather, double thunder) {
		this(id, source, callsign, position, frequencyHz, mode, txPowerWatts, txGainDbi, rxGainDbi,
			transmitting, audio, weather, thunder, true);
	}
}

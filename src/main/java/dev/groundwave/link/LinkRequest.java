package dev.groundwave.link;

import dev.groundwave.space.Vector3;

/** Inputs to the server-authoritative link budget. Positions are world blocks/metres. */
public record LinkRequest(Vector3 tx, Vector3 rx, long frequencyHz, double transmitPowerWatts,
		double txGainDbi, double rxGainDbi, int bandwidthHz, double weather, double thunder) {
	public LinkRequest(Vector3 tx, Vector3 rx, long frequencyHz, double transmitPowerWatts) {
		this(tx, rx, frequencyHz, transmitPowerWatts, 0.0, 0.0, 15_000, 0.0, 0.0);
	}
}

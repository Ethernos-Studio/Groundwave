package dev.groundwave.station;

/** Modulation modes supported by the server-side band shard. */
public enum Modulation {
	FM(15_000.0, 5_000.0),
	USB(2_400.0, 0.0),
	LSB(2_400.0, 0.0),
	AM(8_000.0, 0.0),
	CW(500.0, 0.0);

	private final double ifBandwidthHz;
	private final double deviationHz;

	Modulation(double ifBandwidthHz, double deviationHz) {
		this.ifBandwidthHz = ifBandwidthHz;
		this.deviationHz = deviationHz;
	}

	public double ifBandwidthHz() {
		return ifBandwidthHz;
	}

	public double deviationHz() {
		return deviationHz;
	}
}

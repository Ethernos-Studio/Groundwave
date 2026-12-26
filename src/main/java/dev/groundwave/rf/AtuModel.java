package dev.groundwave.rf;

/**
 * Server-side state of an external AT-100 antenna tuner. One match memory per
 * unit, narrow HF window, and a realistic residual SWR + insertion loss.
 */
public final class AtuModel {
	private long savedFrequencyHz = -1L;
	private double tunedLoadSwr = 1.0;
	private boolean tuning;
	private long tuneStartGameTick;

	public long savedFrequencyHz() { return savedFrequencyHz; }
	public boolean tuning() { return tuning; }

	public void startTune(long frequencyHz, long gameTick) {
		savedFrequencyHz = frequencyHz;
		tunedLoadSwr = 1.0;
		tuning = true;
		tuneStartGameTick = gameTick;
	}

	/** 2 s relay settling, 50 ms/tick. */
	public void tickTune(long gameTick) {
		if (tuning && gameTick - tuneStartGameTick >= 40L) tuning = false;
	}

	public void tuneNow(double loadSwr) {
		tunedLoadSwr = loadSwr;
		tuning = false;
	}

	public void clear() {
		savedFrequencyHz = -1L;
		tunedLoadSwr = 1.0;
		tuning = false;
	}

	/** Residual SWR after an ideal L-network: 1.1 at slight mismatch up to 1.3 at hard loads. */
	public double matchedSwr(double loadSwr) {
		double s = Math.max(1.0, loadSwr);
		return Math.clamp(1.1 + 0.1 * Math.log10(s), 1.1, 1.3);
	}

	public double shownSwr(long frequencyHz, double loadSwr) {
		if (tuning) return loadSwr;
		return TunerMatch.matched(frequencyHz, savedFrequencyHz, loadSwr) ? matchedSwr(loadSwr) : loadSwr;
	}

	public double insertionLossDb(long frequencyHz, double loadSwr) {
		return TunerMatch.matched(frequencyHz, savedFrequencyHz, loadSwr)
			? TunerMatch.insertionLossDb(loadSwr) : 0.0;
	}
}

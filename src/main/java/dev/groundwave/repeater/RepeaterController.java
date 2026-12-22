package dev.groundwave.repeater;

/**
 * Deterministic server-tick state machine for an FM repeater controller.
 * Audio routing and P3-151E TX/RX hardware are supplied by the adapter; this
 * class owns policy: repeat enable, carrier timeout, TX tail, periodic station
 * identification, and DTMF commands.
 */
public final class RepeaterController {
	public enum State { IDLE, RECEIVING, TAIL, TIMEOUT, IDENTIFYING }

	public record Config(int timeoutTicks, int tailTicks, int timeoutReleaseTicks,
			int identIntervalTicks, int identDurationTicks, char dtmfToggle, char dtmfIdent) {
		public Config {
			if (timeoutTicks <= 0 || tailTicks < 0 || timeoutReleaseTicks < 0
				|| identIntervalTicks <= 0 || identDurationTicks <= 0)
				throw new IllegalArgumentException("invalid repeater timing");
		}
	}

	public record Output(State state, boolean transmitterKeyed, boolean userAudioForwarded,
			boolean identActive, boolean timeoutLocked, boolean repeaterEnabled) {
	}

	private final Config config;
	private State state = State.IDLE;
	private boolean repeaterEnabled = true;
	private boolean identPending;
	private int rxTicks;
	private int tailRemaining;
	private int timeoutQuietTicks;
	private int identRemaining;
	private int idleSinceIdent;

	public RepeaterController(Config config) {
		this.config = config;
		this.idleSinceIdent = 0;
	}

	public Config config() {
		return config;
	}

	public boolean repeaterEnabled() {
		return repeaterEnabled;
	}

	public State state() {
		return state;
	}

	/** Process one 50 ms server tick. */
	public Output tick(boolean rxActive) {
		if (!repeaterEnabled) {
			state = State.IDLE;
			rxTicks = 0;
			tailRemaining = 0;
			timeoutQuietTicks = 0;
			identRemaining = 0;
			identPending = false;
			idleSinceIdent = 0;
			return output(false, false, false);
		}
		if (state == State.TIMEOUT) {
			if (!rxActive) timeoutQuietTicks++;
			else timeoutQuietTicks = 0;
			if (timeoutQuietTicks >= config.timeoutReleaseTicks()) state = State.IDLE;
			return output(false, false, false);
		}
		if (state == State.IDENTIFYING) {
			identRemaining--;
			if (identRemaining <= 0) {
				state = State.IDLE;
				idleSinceIdent = 0;
				return tick(rxActive);
			}
			return output(true, false, true);
		}
		if (rxActive) {
			state = State.RECEIVING;
			tailRemaining = 0;
			timeoutQuietTicks = 0;
			idleSinceIdent = 0;
			if (++rxTicks >= config.timeoutTicks()) {
				state = State.TIMEOUT;
				timeoutQuietTicks = 0;
				rxTicks = 0;
				return output(false, false, false);
			}
			return output(true, true, false);
		}
		rxTicks = 0;
		if (state == State.TAIL) {
			if (tailRemaining > 0) tailRemaining--;
			if (tailRemaining == 0) state = State.IDLE;
			else return output(true, false, false);
		}
		if (state == State.RECEIVING) {
			if (config.tailTicks() > 0) {
				state = State.TAIL;
				// This tick itself is the first keyed tail tick.
				tailRemaining = config.tailTicks() - 1;
				return output(true, false, false);
			}
			state = State.IDLE;
		}
		idleSinceIdent++;
		if (identPending || idleSinceIdent >= config.identIntervalTicks()) {
			identPending = false;
			state = State.IDENTIFYING;
			identRemaining = config.identDurationTicks();
			return output(true, false, true);
		}
		return output(false, false, false);
	}

	/** DTMF control is accepted while the controller is powered. */
	public void onDtmf(char digit) {
		if (digit == config.dtmfToggle()) {
			repeaterEnabled = !repeaterEnabled;
			state = State.IDLE;
			rxTicks = 0;
			tailRemaining = 0;
			timeoutQuietTicks = 0;
			identRemaining = 0;
			identPending = false;
		} else if (digit == config.dtmfIdent()) {
			identPending = true;
		}
	}

	private Output output(boolean keyed, boolean userAudio, boolean ident) {
		return new Output(state, keyed, userAudio, ident, state == State.TIMEOUT, repeaterEnabled);
	}
}

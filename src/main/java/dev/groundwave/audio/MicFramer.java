package dev.groundwave.audio;

import java.util.Arrays;

/**
 * Jitter-buffered 50 ms microphone framer. Microphone packets arrive on the
 * network thread asynchronously to server ticks; keeping "the last 2400
 * samples" drops one packet when two arrive in a tick and repeats one when a
 * tick has no packet. This framer preserves FIFO order and exposes one stable
 * frame per game tick.
 */
public final class MicFramer {
	private final int frameSamples;
	private final double[] queue;
	private final double[] current;
	private int head;
	private int size;
	private long frameTick = Long.MIN_VALUE;
	private long lastInputTick = Long.MIN_VALUE;
	private long acceptedSamples;
	private long underrunSamples;
	private long overflowSamples;

	public MicFramer(int frameSamples, int capacityFrames) {
		if (frameSamples <= 0 || capacityFrames <= 0) throw new IllegalArgumentException("invalid framer sizing");
		this.frameSamples = frameSamples;
		this.queue = new double[frameSamples * capacityFrames];
		this.current = new double[frameSamples];
	}

	public void accept(double[] samples, long gameTick) {
		if (samples == null || samples.length == 0) return;
		for (double sample : samples) {
			if (size == queue.length) {
				head = (head + 1) % queue.length;
				size--;
				overflowSamples++;
			}
			queue[(head + size) % queue.length] = sample;
			size++;
			acceptedSamples++;
		}
		lastInputTick = gameTick;
	}

	/** Consumes exactly one frame on the first call in a game tick. */
	public double[] next(long gameTick, int staleTicks) {
		if (lastInputTick == Long.MIN_VALUE || gameTick - lastInputTick > staleTicks) return null;
		if (frameTick != gameTick) {
			frameTick = gameTick;
			for (int i = 0; i < frameSamples; i++) {
				if (size == 0) {
					current[i] = 0.0;
					underrunSamples++;
				} else {
					current[i] = take();
				}
			}
		}
		return current.clone();
	}

	public void clear() {
		Arrays.fill(queue, 0.0);
		Arrays.fill(current, 0.0);
		head = 0;
		size = 0;
		frameTick = Long.MIN_VALUE;
		lastInputTick = Long.MIN_VALUE;
	}

	private double take() {
		double value = queue[head];
		head = (head + 1) % queue.length;
		size--;
		return value;
	}

	public int queuedSamples() {
		return size;
	}

	public long acceptedSamples() {
		return acceptedSamples;
	}

	public long underrunSamples() {
		return underrunSamples;
	}

	public long overflowSamples() {
		return overflowSamples;
	}
}

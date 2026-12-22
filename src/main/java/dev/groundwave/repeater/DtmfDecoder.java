package dev.groundwave.repeater;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Streaming DTMF receiver for the standard 697-1633 Hz matrix. Each block is
 * evaluated with a Goertzel detector; a digit must repeat for two 20 ms blocks
 * and is emitted once per key-down. This is intentionally a small deterministic
 * DSP block so repeater policy can be tested without Minecraft.
 */
public final class DtmfDecoder {
	private static final double[] LOW = {697, 770, 852, 941};
	private static final double[] HIGH = {1209, 1336, 1477, 1633};
	private static final char[][] DIGITS = {
		{'1', '2', '3', 'A'},
		{'4', '5', '6', 'B'},
		{'7', '8', '9', 'C'},
		{'*', '0', '#', 'D'}
	};

	private final double sampleRate;
	private final int blockSamples;
	private final Consumer<Character> listener;
	private final double[] block;
	private int blockIndex;
	private char candidate;
	private int candidateBlocks;
	private int silentBlocks;
	private boolean emitted;

	public DtmfDecoder(double sampleRateHz, double blockMs, Consumer<Character> listener) {
		if (!(sampleRateHz > 0.0) || !(blockMs > 0.0)) throw new IllegalArgumentException("invalid DTMF timing");
		this.sampleRate = sampleRateHz;
		this.blockSamples = Math.max(1, (int)Math.round(sampleRateHz * blockMs / 1000.0));
		this.listener = listener;
		this.block = new double[blockSamples];
	}

	public void push(double sample) {
		block[blockIndex++] = sample;
		if (blockIndex == blockSamples) {
			blockIndex = 0;
			processBlock();
		}
	}

	public void push(double[] samples) {
		for (double sample : samples) push(sample);
	}

	private void processBlock() {
		double[] power = new double[8];
		double total = 0.0;
		for (int i = 0; i < LOW.length; i++) {
			power[i] = goertzel(LOW[i]);
			total += power[i];
		}
		for (int i = 0; i < HIGH.length; i++) {
			power[4 + i] = goertzel(HIGH[i]);
			total += power[4 + i];
		}
		int low = 0, high = 0;
		for (int i = 1; i < 4; i++) {
			if (power[i] > power[low]) low = i;
			if (power[4 + i] > power[4 + high]) high = i;
		}
		int secondLow = strongestExcept(power, 0, 4, low);
		int secondHigh = strongestExcept(power, 4, 8, 4 + high);
		boolean valid = total > 0.0002
			&& power[low] > total * 0.08 && power[4 + high] > total * 0.08
			&& power[low] > power[secondLow] * 1.6 && power[4 + high] > power[secondHigh] * 1.6;
		if (!valid) {
			if (++silentBlocks >= 2) {
				candidate = 0;
				candidateBlocks = 0;
				emitted = false;
			}
			return;
		}
		silentBlocks = 0;
		char digit = DIGITS[low][high];
		if (digit == candidate) candidateBlocks++;
		else {
			candidate = digit;
			candidateBlocks = 1;
			emitted = false;
		}
		if (!emitted && candidateBlocks >= 2) {
			emitted = true;
			if (listener != null) listener.accept(digit);
		}
	}

	private static int strongestExcept(double[] power, int from, int to, int skip) {
		int best = from == skip ? from + 1 : from;
		for (int i = from; i < to; i++) {
			if (i != skip && power[i] > power[best]) best = i;
		}
		return best;
	}

	private double goertzel(double frequencyHz) {
		double w = 2.0 * Math.PI * frequencyHz / sampleRate;
		double coefficient = 2.0 * Math.cos(w);
		double s1 = 0.0, s2 = 0.0;
		for (double x : block) {
			double s0 = x + coefficient * s1 - s2;
			s2 = s1;
			s1 = s0;
		}
		return s1 * s1 + s2 * s2 - coefficient * s1 * s2;
	}
}

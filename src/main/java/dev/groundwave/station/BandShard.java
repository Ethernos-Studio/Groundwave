package dev.groundwave.station;

import dev.groundwave.core.receiver.FmReceiver;
import dev.groundwave.core.receiver.SquelchGate;
import dev.groundwave.core.rf.RfMath;
import dev.groundwave.core.signal.AmBaseband;
import dev.groundwave.core.signal.Awgn;
import dev.groundwave.core.signal.Complex;
import dev.groundwave.core.signal.ComplexLowPass;
import dev.groundwave.core.signal.CwBaseband;
import dev.groundwave.core.signal.FmBaseband;
import dev.groundwave.core.signal.FmModulator;
import dev.groundwave.core.signal.SsbBaseband;
import dev.groundwave.event.EventLog;
import dev.groundwave.link.LinkEngine;
import dev.groundwave.link.LinkReport;
import dev.groundwave.link.LinkRequest;
import dev.groundwave.noise.ReceiverNoise;
import dev.groundwave.space.VirtualWorld;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-authoritative FM/SSB/AM band shard: each tick mixes every in-passband
 * transmitter at each listener using the real link budget, adds P.372 noise,
 * runs the real mode-specific demodulator and returns decoded audio. There is
 * no channel/room concept: same frequency, mode and propagation are what make
 * a signal audible.
 */
public final class BandShard {
	public static final int SAMPLE_RATE = 48_000;
	public static final int FRAME_SAMPLES = 2_400;
	public static final double DEVIATION_HZ = 5_000.0;
	public static final int IF_BANDWIDTH_HZ = 15_000;
	private static final int FM_AUDIO_IF_HZ = 46_000;
	private static final double SQUELCH_DB = 8.0;
	private static final double HYSTERESIS_DB = 2.0;
	private static final double FM_CAPTURE_RATIO_DB = 6.0;

	private final VirtualWorld world;
	private final long noiseSeed;
	private final Map<UUID, VirtualStation> stations = new LinkedHashMap<>();
	private final Map<UUID, ModeReceiver> receivers = new LinkedHashMap<>();
	private final Map<UUID, Map<UUID, FmModulator>> fmModulators = new LinkedHashMap<>();
	private final EventLog eventLog = new EventLog();
	private long ticks;

	public BandShard(VirtualWorld world, long noiseSeed) {
		this.world = world;
		this.noiseSeed = noiseSeed;
	}

	public void putStation(VirtualStation station) {
		putStationSilently(station);
		eventLog.record(ticks, EventLog.Type.PUT, station);
	}

	/** Updates a station (typically an audio frame) without emitting a control-plane event. */
	public void updateStation(VirtualStation station) {
		putStationSilently(station);
	}

	public void removeStation(UUID id) {
		eventLog.recordRemoval(ticks, id);
		removeStationSilently(id);
	}

	private void putStationSilently(VirtualStation station) {
		stations.put(station.id(), station);
	}

	private void removeStationSilently(UUID id) {
		stations.remove(id);
		receivers.remove(id);
		fmModulators.remove(id);
		for (Map<UUID, FmModulator> modulators : fmModulators.values()) {
			modulators.remove(id);
		}
	}

	public EventLog eventLog() {
		return eventLog;
	}

	public Map<UUID, VirtualStation> stations() {
		return Map.copyOf(stations);
	}

	public List<Reception> tick() {
		world.clock().advance();
		ticks++;
		ArrayList<Reception> output = new ArrayList<>(stations.size());
		for (VirtualStation receiver : stations.values()) {
			if (!receiver.receiving() || receiver.transmitting()) {
				continue;
			}
			Modulation mode = receiver.mode();
			Complex[] baseband = new Complex[FRAME_SAMPLES];
			java.util.Arrays.fill(baseband, Complex.ZERO);
			LinkReport bestLink = null;
			UUID bestTransmitter = null;
			double bestSignal = Double.NEGATIVE_INFINITY;
			List<Candidate> candidates = new ArrayList<>();
			for (VirtualStation transmitter : stations.values()) {
				if (transmitter.id().equals(receiver.id()) || !transmitter.transmitting()
					|| transmitter.mode() != mode) {
					continue;
				}
				long offsetHz = transmitter.frequencyHz() - receiver.frequencyHz();
				if (Math.abs(offsetHz) > SAMPLE_RATE * 0.45) {
					continue;
				}
				LinkRequest request = new LinkRequest(transmitter.position(), receiver.position(),
					transmitter.frequencyHz(), transmitter.transmitPowerWatts(),
					transmitter.txGainDbi(), receiver.rxGainDbi(), (int)Math.round(mode.ifBandwidthHz()),
					transmitter.weather(), transmitter.thunder());
				LinkReport link = LinkEngine.evaluate(world, request);
				if (!link.supported()) {
					continue;
				}
				double[] audio = transmitter.audio();
				if (audio.length != FRAME_SAMPLES) {
					double[] padded = new double[FRAME_SAMPLES];
					System.arraycopy(audio, 0, padded, 0, Math.min(audio.length, FRAME_SAMPLES));
					audio = padded;
				}
				candidates.add(new Candidate(transmitter, link, offsetHz, audio,
					RfMath.amplitudeForComplexPowerDbm(link.receivedPowerDbm())));
			}
			List<Candidate> selected = mode == Modulation.FM ? selectFmCapture(candidates) : candidates;
			for (Candidate candidate : selected) {
				VirtualStation transmitter = candidate.transmitter();
				LinkReport link = candidate.link();
				double[] audio = candidate.audio();
				long offsetHz = candidate.offsetHz();
				Complex[] signal = switch (mode) {
					case FM -> fmModulators.computeIfAbsent(receiver.id(), key -> new LinkedHashMap<>())
						.computeIfAbsent(transmitter.id(), key -> new FmModulator())
						.modulate(audio, SAMPLE_RATE, DEVIATION_HZ, offsetHz);
					case USB -> SsbBaseband.modulate(audio, SAMPLE_RATE, offsetHz, true);
					case LSB -> SsbBaseband.modulate(audio, SAMPLE_RATE, offsetHz, false);
					case AM -> AmBaseband.modulate(audio, SAMPLE_RATE, offsetHz, 0.8);
					case CW -> CwBaseband.modulate(audio, SAMPLE_RATE, offsetHz);
				};
				double amplitude = candidate.amplitude();
				for (int i = 0; i < baseband.length; i++) {
					baseband[i] = baseband[i].add(signal[i].scale(amplitude));
				}
				if (link.receivedPowerDbm() > bestSignal) {
					bestSignal = link.receivedPowerDbm();
					bestLink = link;
					bestTransmitter = transmitter.id();
				}
			}
			double noiseFloorDbm = ReceiverNoise.floor(receiver.frequencyHz(), (int)Math.round(mode.ifBandwidthHz()),
				world.noiseEnvironment().index(), world.clock().daylight() ? 1.0 : 0.0,
				receiver.weather(), receiver.thunder());
			long seed = noiseSeed ^ receiver.id().getLeastSignificantBits() ^ (ticks * 0x9E3779B97F4A7C15L);
			Awgn.add(baseband, Math.pow(10.0, noiseFloorDbm / 10.0), seed);
			ModeReceiver modeReceiver = receivers.computeIfAbsent(receiver.id(),
				ignored -> new ModeReceiver(receiver.mode()));
			Decoded decoded = modeReceiver.receive(baseband, noiseFloorDbm);
			output.add(new Reception(receiver.id(), receiver.callsign(), decoded.audio(), decoded.snrDb(),
				decoded.signalPowerDbm(), decoded.squelched(), bestLink, bestTransmitter));
		}
		return output;
	}

	/**
	 * FM capture effect for co-channel transmitters. If the strongest signal
	 * exceeds the combined rest by 6 dB it captures the detector; otherwise all
	 * signals interfere. A deterministic ±2 Hz oscillator offset prevents two
	 * nominally identical carriers from adding as one clean phasor.
	 */
	private static List<Candidate> selectFmCapture(List<Candidate> all) {
		if (all.size() <= 1) return all;
		Candidate strongest = null;
		double strongestPower = 0.0, totalPower = 0.0;
		for (Candidate candidate : all) {
			double power = Math.pow(10.0, candidate.link().receivedPowerDbm() / 10.0);
			totalPower += power;
			if (power > strongestPower) {
				strongestPower = power;
				strongest = candidate;
			}
		}
		double restPower = Math.max(0.0, totalPower - strongestPower);
		if (strongest != null && restPower > 0.0
			&& 10.0 * Math.log10(strongestPower / restPower) >= FM_CAPTURE_RATIO_DB) {
			return List.of(strongest);
		}
		List<Candidate> interfered = new ArrayList<>(all.size());
		for (Candidate candidate : all) {
			long offset = Math.floorMod(candidate.transmitter().id().getLeastSignificantBits(), 5L) - 2L;
			interfered.add(new Candidate(candidate.transmitter(), candidate.link(),
				candidate.offsetHz() + offset, candidate.audio(), candidate.amplitude()));
		}
		return interfered;
	}

	/**
	 * Deterministically replay a control-event log from a saved start clock.
	 * The world clock is reset to {@code startTicks}; the same seed, world and
	 * event log reproduce every audio sample of every tick.
	 */
	public static List<List<Reception>> replay(VirtualWorld world, long noiseSeed, long startTicks,
			EventLog eventLog, int tickCount) {
		world.clock().setTicks(startTicks);
		BandShard shard = new BandShard(world, noiseSeed);
		List<EventLog.Event> events = eventLog.events();
		int at = 0;
		List<List<Reception>> frames = new ArrayList<>(tickCount);
		for (long t = 0; t < tickCount; t++) {
			while (at < events.size() && events.get(at).tick() <= t) {
				EventLog.Event event = events.get(at++);
				if (event.type() == EventLog.Type.PUT) {
					shard.putStationSilently(event.station());
				} else {
					shard.removeStationSilently(event.station().id());
				}
			}
			frames.add(shard.tick());
		}
		return frames;
	}

	private record Decoded(double[] audio, double snrDb, double signalPowerDbm, boolean squelched) {
	}

	private static final class ModeReceiver {
		private final Modulation mode;
		private final FmReceiver fm;
		private final ComplexLowPass ifFilter;
		private final SquelchGate squelch;

		private ModeReceiver(Modulation mode) {
			this.mode = mode;
			if (mode == Modulation.FM) {
				// Keep the audio path wide enough for the 5 kHz deviation plus
				// SSTV/data sidebands. The three-pole ComplexLowPass at 7.5 kHz
				// otherwise removed 4-7 dB of those sidebands and broke SSTV
				// decoding even with perfect SNR.
				this.fm = new FmReceiver(SAMPLE_RATE, DEVIATION_HZ,
					Math.max((int)Math.round(mode.ifBandwidthHz()), FM_AUDIO_IF_HZ),
					SQUELCH_DB, HYSTERESIS_DB, 1024);
				this.ifFilter = null;
				this.squelch = null;
			} else {
				this.fm = null;
				this.ifFilter = new ComplexLowPass(mode.ifBandwidthHz() * 0.5, SAMPLE_RATE, 3);
				this.squelch = new SquelchGate(SQUELCH_DB, HYSTERESIS_DB);
			}
		}

		private Decoded receive(Complex[] baseband, double noiseFloorDbm) {
			if (mode == Modulation.FM) {
				FmReceiver.Result result = fm.receive(baseband, noiseFloorDbm);
				return new Decoded(result.audio(), result.snrDb(), result.signalPowerDbm(), result.squelched());
			}
			Complex[] filtered = ifFilter.process(baseband);
			double totalPower = 0.0;
			for (Complex sample : filtered) {
				totalPower += sample.absSq();
			}
			totalPower /= Math.max(1, filtered.length);
			double noisePower = Math.pow(10.0, noiseFloorDbm / 10.0);
			double signalPower = Math.max(0.0, totalPower - noisePower);
			double snrDb = 10.0 * Math.log10(Math.max(signalPower, 1e-300) / Math.max(noisePower, 1e-300));
			boolean open = squelch.update(snrDb);
			double[] audio = new double[filtered.length];
			if (open) {
				audio = switch (mode) {
					case AM -> {
						// BandShard baseband amplitude is 10^(dBm/20), not unit carrier.
						// Normalise by the measured mean carrier before envelope detection,
						// otherwise AM output is a huge DC offset and produces clicks.
						double carrier = 0.0;
						for (Complex sample : filtered) carrier += sample.abs();
						carrier = Math.max(1.0e-12, carrier / Math.max(1, filtered.length));
						Complex[] normalised = new Complex[filtered.length];
						for (int i = 0; i < filtered.length; i++) normalised[i] = filtered[i].scale(1.0 / carrier);
						yield AmBaseband.demodulate(normalised, 0.8);
					}
					case CW -> CwBaseband.demodulate(filtered, SAMPLE_RATE, CwBaseband.SIDETONE_HZ);
					default -> SsbBaseband.demodulate(filtered, SAMPLE_RATE, 0.0);
				};
			}
			return new Decoded(audio, snrDb, RfMath.complexPowerDbm(totalPower), !open);
		}
	}

	public record Reception(UUID receiverId, String callsign, double[] audio, double snrDb,
			double signalPowerDbm, boolean squelched, LinkReport bestLink, UUID transmitterId) {
	}

	private record Candidate(VirtualStation transmitter, LinkReport link, long offsetHz,
			double[] audio, double amplitude) {
	}
}

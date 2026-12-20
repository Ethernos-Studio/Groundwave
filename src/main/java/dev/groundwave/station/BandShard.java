package dev.groundwave.station;

import dev.groundwave.core.receiver.FmReceiver;
import dev.groundwave.core.rf.RfMath;
import dev.groundwave.core.signal.Awgn;
import dev.groundwave.core.signal.Complex;
import dev.groundwave.core.signal.FmBaseband;
import dev.groundwave.link.LinkEngine;
import dev.groundwave.link.LinkReport;
import dev.groundwave.link.LinkRequest;
import dev.groundwave.noise.ReceiverNoise;
import dev.groundwave.space.Vector3;
import dev.groundwave.space.VirtualWorld;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-authoritative FM band shard: each tick mixes every in-passband
 * transmitter at each listener using the real link budget, adds P.372 noise,
 * runs the real FM discriminator and returns decoded audio. There is no
 * channel/room concept: same frequency plus propagation is what makes a signal
 * audible.
 */
public final class BandShard {
	public static final int SAMPLE_RATE = 48_000;
	public static final int FRAME_SAMPLES = 2_400;
	public static final double DEVIATION_HZ = 5_000.0;
	public static final int IF_BANDWIDTH_HZ = 15_000;
	private static final double SQUELCH_DB = 8.0;
	private static final double HYSTERESIS_DB = 2.0;

	private final VirtualWorld world;
	private final long noiseSeed;
	private final Map<UUID, VirtualStation> stations = new LinkedHashMap<>();
	private final Map<UUID, FmReceiver> receivers = new LinkedHashMap<>();
	private long ticks;

	public BandShard(VirtualWorld world, long noiseSeed) {
		this.world = world;
		this.noiseSeed = noiseSeed;
	}

	public void putStation(VirtualStation station) {
		stations.put(station.id(), station);
	}

	public void removeStation(UUID id) {
		stations.remove(id);
		receivers.remove(id);
	}

	public Map<UUID, VirtualStation> stations() {
		return Map.copyOf(stations);
	}

	public List<Reception> tick() {
		world.clock().advance();
		ticks++;
		ArrayList<Reception> output = new ArrayList<>(stations.size());
		for (VirtualStation receiver : stations.values()) {
			Complex[] baseband = new Complex[FRAME_SAMPLES];
			java.util.Arrays.fill(baseband, Complex.ZERO);
			LinkReport bestLink = null;
			double bestSignal = Double.NEGATIVE_INFINITY;
			for (VirtualStation transmitter : stations.values()) {
				if (transmitter.id().equals(receiver.id()) || !transmitter.transmitting()) {
					continue;
				}
				long offsetHz = transmitter.frequencyHz() - receiver.frequencyHz();
				if (Math.abs(offsetHz) > SAMPLE_RATE * 0.45) {
					continue;
				}
				LinkRequest request = new LinkRequest(transmitter.position(), receiver.position(),
					transmitter.frequencyHz(), transmitter.transmitPowerWatts(),
					transmitter.txGainDbi(), receiver.rxGainDbi(), IF_BANDWIDTH_HZ,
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
				Complex[] signal = FmBaseband.modulate(audio, SAMPLE_RATE, DEVIATION_HZ, offsetHz);
				double amplitude = RfMath.amplitudeForComplexPowerDbm(link.receivedPowerDbm());
				for (int i = 0; i < baseband.length; i++) {
					baseband[i] = baseband[i].add(signal[i].scale(amplitude));
				}
				if (link.receivedPowerDbm() > bestSignal) {
					bestSignal = link.receivedPowerDbm();
					bestLink = link;
				}
			}
			double noiseFloorDbm = ReceiverNoise.floor(receiver.frequencyHz(), IF_BANDWIDTH_HZ,
				world.noiseEnvironment().index(), world.clock().daylight() ? 1.0 : 0.0,
				receiver.weather(), receiver.thunder());
			long seed = noiseSeed ^ receiver.id().getLeastSignificantBits() ^ (ticks * 0x9E3779B97F4A7C15L);
			Awgn.add(baseband, Math.pow(10.0, noiseFloorDbm / 10.0), seed);
			FmReceiver fm = receivers.computeIfAbsent(receiver.id(), ignored ->
				new FmReceiver(SAMPLE_RATE, DEVIATION_HZ, IF_BANDWIDTH_HZ, SQUELCH_DB, HYSTERESIS_DB, 1024));
			FmReceiver.Result result = fm.receive(baseband, noiseFloorDbm);
			output.add(new Reception(receiver.id(), receiver.callsign(), result.audio(), result.snrDb(),
				result.signalPowerDbm(), result.squelched(), bestLink));
		}
		return output;
	}

	public record Reception(UUID receiverId, String callsign, double[] audio, double snrDb,
			double signalPowerDbm, boolean squelched, LinkReport bestLink) {
	}
}

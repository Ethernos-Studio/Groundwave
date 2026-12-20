package dev.groundwave.station;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.groundwave.space.NoiseEnvironment;
import dev.groundwave.space.SimpleVirtualWorld;
import dev.groundwave.space.TerrainProvider;
import dev.groundwave.space.Vector3;
import dev.groundwave.space.WorldClock;
import java.util.UUID;
import java.util.List;
import org.junit.jupiter.api.Test;

class BandShardTest {
	private static final long FREQ = 145_500_000L;

	private static SimpleVirtualWorld world() {
		return new SimpleVirtualWorld(new WorldClock(6000L), 45.0, 0.0, 1.0,
			TerrainProvider.flat(-60), NoiseEnvironment.RURAL);
	}

	private static double[] tone(double hz) {
		double[] audio = new double[BandShard.FRAME_SAMPLES];
		for (int i = 0; i < audio.length; i++) {
			audio[i] = 0.5 * Math.sin(2.0 * Math.PI * hz * i / BandShard.SAMPLE_RATE);
		}
		return audio;
	}

	private static double rms(double[] audio) {
		double sum = 0.0;
		for (double v : audio) sum += v * v;
		return Math.sqrt(sum / Math.max(1, audio.length));
	}

	@Test
	void sameFrequencyStationHearsServerDemodulatedAudio() {
		BandShard shard = new BandShard(world(), 1234L);
		UUID txId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID rxId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		shard.putStation(new VirtualStation(txId, "Q1TX", new Vector3(0, 68, 0), FREQ, 5.0, true, tone(1000)));
		shard.putStation(new VirtualStation(rxId, "Q1RX", new Vector3(100, 68, 0), FREQ, 5.0, false, tone(1000)));
		var result = shard.tick().stream().filter(r -> r.receiverId().equals(rxId)).findFirst().orElseThrow();
		assertFalse(result.squelched());
		assertTrue(rms(result.audio()) > 0.02);
		assertTrue(result.snrDb() > 8.0);
		assertNotNull(result.bestLink());
		assertTrue(result.bestLink().explanation().contains("VHF/UHF"));
	}

	@Test
	void ssbAndAmModesAlsoDecodeServerSide() {
		for (Modulation mode : new Modulation[]{Modulation.USB, Modulation.LSB, Modulation.AM}) {
			BandShard shard = new BandShard(world(), 1234L);
			UUID txId = UUID.fromString("00000000-0000-0000-0000-000000000001");
			UUID rxId = UUID.fromString("00000000-0000-0000-0000-000000000002");
			shard.putStation(new VirtualStation(txId, "Q1TX", new Vector3(0, 68, 0), FREQ, 5.0, true, tone(1000), mode));
			shard.putStation(new VirtualStation(rxId, "Q1RX", new Vector3(100, 68, 0), FREQ, 5.0, false, tone(1000), mode));
			var result = shard.tick().stream().filter(r -> r.receiverId().equals(rxId)).findFirst().orElseThrow();
			assertFalse(result.squelched(), mode.name());
			assertTrue(rms(result.audio()) > 0.005, mode.name());
			assertTrue(result.snrDb() > 8.0, mode.name());
		}
	}

	@Test
	void cwKeyingIsDecodedToServerSidetone() {
		BandShard shard = new BandShard(world(), 1234L);
		UUID txId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID rxId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		double[] keying = new double[BandShard.FRAME_SAMPLES];
		for (int i = 0; i < 1200; i++) keying[i] = 1.0;
		shard.putStation(new VirtualStation(txId, "Q1TX", new Vector3(0, 68, 0), FREQ, 5.0, true, keying,
			Modulation.CW));
		shard.putStation(new VirtualStation(rxId, "Q1RX", new Vector3(100, 68, 0), FREQ, 5.0, false, keying,
			Modulation.CW));
		var result = shard.tick().stream().filter(r -> r.receiverId().equals(rxId)).findFirst().orElseThrow();
		assertFalse(result.squelched());
		assertTrue(rms(result.audio()) > 0.002);
		assertTrue(result.bestLink() != null);
	}

	@Test
	void frequencyOffsetStackIsFilteredAndSquelched() {
		BandShard shard = new BandShard(world(), 1234L);
		UUID txId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID rxId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		shard.putStation(new VirtualStation(txId, "Q1TX", new Vector3(0, 68, 0), FREQ, 5.0, true, tone(1000)));
		shard.putStation(new VirtualStation(rxId, "Q1RX", new Vector3(100, 68, 0), FREQ + 30_000, 5.0, false, tone(1000)));
		var result = shard.tick().stream().filter(r -> r.receiverId().equals(rxId)).findFirst().orElseThrow();
		assertTrue(result.squelched() || rms(result.audio()) < 0.01);
	}

	@Test
	void shardIsDeterministicForSameSeedAndInput() {
		UUID txId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID rxId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		BandShard a = new BandShard(world(), 42L);
		BandShard b = new BandShard(world(), 42L);
		for (BandShard shard : new BandShard[]{a, b}) {
			shard.putStation(new VirtualStation(txId, "Q1TX", new Vector3(0, 68, 0), FREQ, 5.0, true, tone(1000)));
			shard.putStation(new VirtualStation(rxId, "Q1RX", new Vector3(100, 68, 0), FREQ, 5.0, false, tone(1000)));
		}
		double[] x = a.tick().stream().filter(r -> r.receiverId().equals(rxId)).findFirst().orElseThrow().audio();
		double[] y = b.tick().stream().filter(r -> r.receiverId().equals(rxId)).findFirst().orElseThrow().audio();
		assertEquals(x.length, y.length);
		for (int i = 0; i < x.length; i++) {
			assertEquals(x[i], y[i], 0.0);
		}
	}

	@Test
	void recordedEventLogReplaysEveryAudioSampleExactly() {
		BandShard original = new BandShard(world(), 77L);
		UUID txId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID rxId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		original.putStation(new VirtualStation(txId, "Q1TX", new Vector3(0, 68, 0), FREQ, 5.0, true, tone(1000)));
		original.putStation(new VirtualStation(rxId, "Q1RX", new Vector3(100, 68, 0), FREQ, 5.0, false, tone(1000)));
		List<BandShard.Reception> liveFrame0 = original.tick();
		List<BandShard.Reception> liveFrame1 = original.tick();
		List<List<BandShard.Reception>> replay = BandShard.replay(world(), 77L, 6000L, original.eventLog(), 2);
		for (int frame = 0; frame < 2; frame++) {
			double[] live = (frame == 0 ? liveFrame0 : liveFrame1).stream()
				.filter(r -> r.receiverId().equals(rxId)).findFirst().orElseThrow().audio();
			double[] copy = replay.get(frame).stream()
				.filter(r -> r.receiverId().equals(rxId)).findFirst().orElseThrow().audio();
			assertEquals(live.length, copy.length);
			for (int i = 0; i < live.length; i++) {
				assertEquals(live[i], copy[i], 0.0);
			}
		}
	}
}

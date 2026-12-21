package dev.groundwave.station;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.groundwave.space.NoiseEnvironment;
import dev.groundwave.space.SimpleVirtualWorld;
import dev.groundwave.space.TerrainProvider;
import dev.groundwave.space.Vector3;
import dev.groundwave.space.WorldClock;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RadioBusInteropTest {
	@Test
	void skyfieldTransmitterIsReceivedByHamradioReceiverOnSameChannel() {
		SimpleVirtualWorld world = new SimpleVirtualWorld(new WorldClock(6000), 45, 0, 1,
			TerrainProvider.flat(-60), NoiseEnvironment.RURAL);
		RadioBus bus = new RadioBus(world, 42L);
		UUID skyfield = UUID.fromString("00000000-0000-0000-0000-00000000f1e1");
		UUID hamradio = UUID.fromString("00000000-0000-0000-0000-00000000a4d1");
		double[] tone = new double[BandShard.FRAME_SAMPLES];
		for (int i = 0; i < tone.length; i++) {
			tone[i] = 0.4 * Math.sin(2.0 * Math.PI * 1000.0 * i / BandShard.SAMPLE_RATE);
		}
		bus.put(new StationEndpoint(skyfield, "skyfield", "SKY-1", new Vector3(0, 68, 0),
			145_500_000L, Modulation.FM, 5.0, 0.0, 0.0, true, tone, 0.0, 0.0, false));
		bus.put(new StationEndpoint(hamradio, "hamradio", "HAM-1", new Vector3(1000, 68, 0),
			145_500_000L, Modulation.FM, 5.0, 0.0, 0.0, false, new double[0], 0.0, 0.0));
		var receptions = bus.tick();
		var rx = receptions.stream().filter(r -> r.receiverId().equals(hamradio)).findFirst().orElseThrow();
		assertEquals("hamradio", rx.receiverSource());
		assertEquals(BandShard.FRAME_SAMPLES, rx.audio().length);
		assertNotNull(rx.bestLink());
		assertTrue(rx.bestLink().supported());
		assertTrue(rx.snrDb() > 0.0);
	}

	@Test
	void adapterCanResampleBandAudioFor16kHamradioFrames() {
		double[] frame = new double[BandShard.FRAME_SAMPLES];
		double[] resampled = dev.groundwave.audio.AudioResampler.linear(frame, 800);
		assertEquals(800, resampled.length);
	}
}

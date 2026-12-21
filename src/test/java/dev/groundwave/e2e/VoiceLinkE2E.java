package dev.groundwave.e2e;

import dev.groundwave.audio.Agc;
import dev.groundwave.audio.AudioResampler;
import dev.groundwave.audio.ComplexMixer;
import dev.groundwave.audio.IfFilter;
import dev.groundwave.audio.PcmCompanding;
import dev.groundwave.audio.SstvModem;
import dev.groundwave.audio.SstvModes;
import dev.groundwave.space.NoiseEnvironment;
import dev.groundwave.space.SimpleVirtualWorld;
import dev.groundwave.space.TerrainProvider;
import dev.groundwave.space.Vector3;
import dev.groundwave.space.WorldClock;
import dev.groundwave.station.BandShard;
import dev.groundwave.station.Modulation;
import dev.groundwave.station.VirtualStation;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;

/**
 * Offline DSP/session E2E for the exact Groundwave BandShard + HamRadio
 * ChannelFrame companding/filter/AGC path. It deliberately does not pretend to
 * model Minecraft networking; it strips that variable while keeping the same
 * audio/DSP calls so a recorded speech/SSTV clip can be evaluated every run.
 *
 * Usage: VoiceLinkE2E <voice.wav> <sstv.wav> <out-voice.wav>
 */
public final class VoiceLinkE2E {
	private static final UUID TX = UUID.fromString("00000000-0000-0000-0000-00000000a001");
	private static final UUID RX = UUID.fromString("00000000-0000-0000-0000-00000000a002");
	private static final long HZ = 145_500_000L;

	public static void main(String[] args) throws Exception {
		if (args.length < 3) {
			throw new IllegalArgumentException("usage: VoiceLinkE2E <voice.wav> <sstv.wav> <out-voice.wav>");
		}
		double[] voice48 = read48k(new File(args[0]));
		double[] output = runVoice(voice48, null);
		write16k(new File(args[2]), output);
		double[] input16 = AudioResampler.linear(voice48, output.length);
		System.out.printf(java.util.Locale.ROOT,
			"VOICE samples=%d rmsIn=%.5f rmsOut=%.5f peakOut=%.5f clipped=%d corr=%.4f envelopeCorr=%.4f%n",
			output.length, rms(input16), rms(output), peak(output), clipped(output),
			correlation(input16, output), envelopeCorrelation(input16, output));
		double[] micOutput = runVoiceMicJitter(voice48);
		String micOut = args[2].replace(".wav", "-mic-jitter.wav");
		write16k(new File(micOut), micOutput);
		double[] micInput16 = AudioResampler.linear(voice48, micOutput.length);
		System.out.printf(java.util.Locale.ROOT,
			"VOICE_MIC_JITTER samples=%d rmsIn=%.5f rmsOut=%.5f peak=%.5f clipped=%d corr=%.4f envelopeCorr=%.4f%n",
			micOutput.length, rms(micInput16), rms(micOutput), peak(micOutput), clipped(micOutput),
			correlation(micInput16, micOutput), envelopeCorrelation(micInput16, micOutput));

		double[] sstv48 = read48k(new File(args[1]));
		printSstv("direct16k", decodeDirect(sstv48));
		printSstv("fm_discriminator_only", decodeFmOnly(sstv48));
		printSstv("fm_receiver_15k", decodeFmReceiverOnly(sstv48, 15_000));
		printSstv("fm_receiver_30k", decodeFmReceiverOnly(sstv48, 30_000));
		printSstv("fm_receiver_46k", decodeFmReceiverOnly(sstv48, 46_000));
		printSstv("fm_receiver_46k_noisy", decodeFmReceiverNoisy(sstv48));
		printSstv("bandshard16k_raw", runSstvRaw(sstv48));
		printSstv("bandshard16k_client", runSstv(sstv48));
	}

	private static double[] runVoiceMicJitter(double[] voice48) {
		int[] tick = new int[1];
		BandShard shard = newShard(tick);
		dev.groundwave.audio.MicFramer framer = new dev.groundwave.audio.MicFramer(2400, 4);
		dev.groundwave.audio.Agc micAgc = new dev.groundwave.audio.Agc(8.0, 220.0, 10.0, 48_000);
		WithHemisphere client = new WithHemisphere();
		List<Double> out = new ArrayList<>();
		// Mic packets are produced one 50 ms frame at a time but delivered with
		// network jitter: sometimes 0, 1 or 2 frames in a server tick.
		int nextFrame = 0;
		int[] delivery = {0, 2, 1, 1, 2, 0, 1, 1};
		long gameTick = 0;
		while (nextFrame * 2400 < voice48.length) {
			int count = delivery[(int)(gameTick % delivery.length)];
			for (int n = 0; n < count && nextFrame * 2400 < voice48.length; n++, nextFrame++) {
				double[] frame = new double[2400];
				int from = nextFrame * 2400;
				int len = Math.min(2400, voice48.length - from);
				for (int i = 0; i < len; i++) frame[i] = micAgc.apply(voice48[from + i]);
				framer.accept(frame, gameTick);
			}
			double[] audio = framer.next(gameTick, 10);
			if (audio == null) audio = new double[2400];
			shard.updateStation(new VirtualStation(TX, "SKY", new Vector3(0, 68, 0), HZ, 5.0,
				0.0, 0.0, true, audio, 0.0, 0.0, Modulation.FM, false));
			shard.updateStation(new VirtualStation(RX, "RX", new Vector3(1000, 68, 0), HZ, 5.0,
				0.0, 0.0, false, new double[0], 0.0, 0.0, Modulation.FM, true));
			var receptions = shard.tick();
			var rx = receptions.stream().filter(r -> r.receiverId().equals(RX)).findFirst().orElse(null);
			if (rx != null) {
				client.pushToHamradio(AudioResampler.linear(rx.audio(), 800),
					rx.bestLink() == null ? -80.0 : rx.bestLink().receivedPowerDbm());
				for (double sample : client.drained16()) out.add(sample);
			}
			gameTick++;
		}
		double[] result = new double[out.size()];
		for (int i = 0; i < result.length; i++) result[i] = out.get(i);
		return result;
	}

	private static SstvModem.Image decodeFmReceiverNoisy(double[] sstv48) {
		List<SstvModem.Image> images = new ArrayList<>();
		SstvModem.Decoder decoder = new SstvModem.Decoder(images::add);
		dev.groundwave.core.signal.FmModulator modulator = new dev.groundwave.core.signal.FmModulator();
		dev.groundwave.core.receiver.FmReceiver receiver = new dev.groundwave.core.receiver.FmReceiver(
			48_000, 5_000, 46_000, 8.0, 2.0, 1024);
		double noiseFloorDb = dev.groundwave.noise.ReceiverNoise.floor(145_500_000L, 15_000, 1, 1.0, 0.0, 0.0);
		double amplitude = dev.groundwave.core.rf.RfMath.amplitudeForComplexPowerDbm(-38.72);
		List<Double> audio = new ArrayList<>();
		long tick = 0;
		for (int at = 0; at < sstv48.length; at += 2400) {
			double[] chunk = new double[2400];
			System.arraycopy(sstv48, at, chunk, 0, Math.min(2400, sstv48.length - at));
			var signal = modulator.modulate(chunk, 48_000, 5_000, 0.0);
			for (int i = 0; i < signal.length; i++) signal[i] = signal[i].scale(amplitude);
			dev.groundwave.core.signal.Awgn.add(signal, Math.pow(10.0, noiseFloorDb / 10.0),
				0x47574C494E4BL ^ (++tick * 0x9E3779B97F4A7C15L));
			var result = receiver.receive(signal, noiseFloorDb);
			if (tick == 1 || tick == 2 || tick == 10) {
				System.out.printf(java.util.Locale.ROOT, "DEBUG noisy tick=%d rms=%.5f snr=%.2f s100=%.5f s101=%.5f%n",
					tick, rms(result.audio()), result.snrDb(), result.audio()[100], result.audio()[101]);
			}
			for (double v : result.audio()) audio.add(v);
		}
		double[] raw = new double[audio.size()];
		for (int i = 0; i < raw.length; i++) raw[i] = audio.get(i);
		for (double sample : AudioResampler.linear(raw, (int)Math.round(raw.length / 3.0))) decoder.push(sample);
		return images.isEmpty() ? null : images.get(images.size() - 1);
	}

	private static SstvModem.Image decodeFmReceiverOnly(double[] sstv48, double bandwidthHz) {
		List<SstvModem.Image> images = new ArrayList<>();
		SstvModem.Decoder decoder = new SstvModem.Decoder(images::add);
		dev.groundwave.core.signal.FmModulator modulator = new dev.groundwave.core.signal.FmModulator();
		dev.groundwave.core.receiver.FmReceiver receiver = new dev.groundwave.core.receiver.FmReceiver(
			48_000, 5_000, bandwidthHz, 8.0, 2.0, 1024);
		List<Double> audio = new ArrayList<>();
		for (int at = 0; at < sstv48.length; at += 2400) {
			double[] chunk = new double[2400];
			System.arraycopy(sstv48, at, chunk, 0, Math.min(2400, sstv48.length - at));
			var signal = modulator.modulate(chunk, 48_000, 5_000, 0.0);
			var result = receiver.receive(signal, -200.0);
			for (double v : result.audio()) audio.add(v);
		}
		double[] raw = new double[audio.size()];
		for (int i = 0; i < raw.length; i++) raw[i] = audio.get(i);
		for (double sample : AudioResampler.linear(raw, (int)Math.round(raw.length / 3.0))) decoder.push(sample);
		return images.isEmpty() ? null : images.get(images.size() - 1);
	}

	private static SstvModem.Image decodeFmOnly(double[] sstv48) {
		List<SstvModem.Image> images = new ArrayList<>();
		SstvModem.Decoder decoder = new SstvModem.Decoder(images::add);
		dev.groundwave.core.signal.FmModulator modulator = new dev.groundwave.core.signal.FmModulator();
		List<Double> audio = new ArrayList<>();
		for (int at = 0; at < sstv48.length; at += 2400) {
			double[] chunk = new double[2400];
			System.arraycopy(sstv48, at, chunk, 0, Math.min(2400, sstv48.length - at));
			var signal = modulator.modulate(chunk, 48_000, 5_000, 0.0);
			double[] recovered = dev.groundwave.core.signal.FmBaseband.discriminate(signal, 48_000, 5_000);
			for (double v : recovered) audio.add(v);
		}
		double[] raw = new double[audio.size()];
		for (int i = 0; i < raw.length; i++) raw[i] = audio.get(i);
		for (double sample : AudioResampler.linear(raw, (int)Math.round(raw.length / 3.0))) decoder.push(sample);
		return images.isEmpty() ? null : images.get(images.size() - 1);
	}

	private static void printSstv(String name, SstvModem.Image decoded) {
		System.out.println("SSTV " + name + " decoded=" + (decoded != null) + " mode="
			+ (decoded == null ? "-" : decoded.mode().name()) + " size="
			+ (decoded == null ? "-" : decoded.pixels().getWidth() + "x" + decoded.pixels().getHeight()));
	}

	private static SstvModem.Image decodeDirect(double[] sstv48) {
		List<SstvModem.Image> images = new ArrayList<>();
		SstvModem.Decoder decoder = new SstvModem.Decoder(images::add);
		double[] pcm16 = AudioResampler.linear(sstv48, (int)Math.round(sstv48.length / 3.0));
		for (double sample : pcm16) decoder.push(sample);
		return images.isEmpty() ? null : images.get(images.size() - 1);
	}

	private static SstvModem.Image runSstvRaw(double[] sstv48) {
		int[] tick = new int[1];
		BandShard shard = newShard(tick);
		List<SstvModem.Image> images = new ArrayList<>();
		SstvModem.Decoder decoder = new SstvModem.Decoder(images::add);
		int frames = 0, squelched = 0, silent = 0;
		double snrSum = 0;
		for (int at = 0; at < sstv48.length; at += 2400) {
			double[] chunk = new double[2400];
			System.arraycopy(sstv48, at, chunk, 0, Math.min(2400, sstv48.length - at));
			shard.updateStation(new VirtualStation(TX, "SKY", new Vector3(0, 68, 0), HZ, 5.0,
				0.0, 0.0, true, chunk, 0.0, 0.0, Modulation.FM, false));
			shard.updateStation(new VirtualStation(RX, "RX", new Vector3(1000, 68, 0), HZ, 5.0,
				0.0, 0.0, false, new double[0], 0.0, 0.0, Modulation.FM, true));
			var receptions = shard.tick();
			var rx = receptions.stream().filter(r -> r.receiverId().equals(RX)).findFirst().orElse(null);
			if (rx == null) continue;
			frames++;
			snrSum += rx.snrDb();
			if (frames == 1 || frames == 2 || frames == 10) {
				System.out.printf(java.util.Locale.ROOT,
					"SSTV frame=%d rx.snr=%.2f rx.signalDbm=%.2f linkRecv=%.2f pathLoss=%.2f audioRms=%.5f s100=%.5f s101=%.5f%n", frames,
					rx.snrDb(), rx.signalPowerDbm(), rx.bestLink() == null ? 0 : rx.bestLink().receivedPowerDbm(),
					rx.bestLink() == null ? 0 : rx.bestLink().pathLossDb(), rms(rx.audio()),
					rx.audio()[100], rx.audio()[101]);
			}
			if (rx.squelched()) squelched++;
			boolean any = false;
			for (double v : rx.audio()) if (v != 0.0) { any = true; break; }
			if (!any) silent++;
			for (double sample : AudioResampler.linear(rx.audio(), 800)) decoder.push(sample);
		}
		System.out.printf(java.util.Locale.ROOT, "SSTV raw frames=%d squelched=%d silent=%d avgSnr=%.2f dB%n",
			frames, squelched, silent, frames == 0 ? 0 : snrSum / frames);
		return images.isEmpty() ? null : images.get(images.size() - 1);
	}

	private static BandShard newShard(int[] tick) {
		SimpleVirtualWorld world = new SimpleVirtualWorld(new WorldClock(6000), 45, 0, 1,
			TerrainProvider.flat(-60), NoiseEnvironment.RURAL);
		BandShard shard = new BandShard(world, 0x47574C494E4BL);
		tick[0] = 0;
		return shard;
	}

	private static List<Double> runCommon(double[] audio48, boolean downlinkToHamradio) {
		int[] tick = new int[1];
		BandShard shard = newShard(tick);
		List<Double> out = new ArrayList<>();
		WithHemisphere ctx = downlinkToHamradio ? new WithHemisphere() : null;
		for (int at = 0; at < audio48.length; at += 2400) {
			double[] chunk = new double[2400];
			System.arraycopy(audio48, at, chunk, 0, Math.min(2400, audio48.length - at));
			shard.updateStation(new VirtualStation(TX, "SKY", new Vector3(0, 68, 0), HZ, 5.0,
				0.0, 0.0, true, chunk, 0.0, 0.0, Modulation.FM, false));
			shard.updateStation(new VirtualStation(RX, "RX", new Vector3(1000, 68, 0), HZ, 5.0,
				0.0, 0.0, false, new double[0], 0.0, 0.0, Modulation.FM, true));
			var receptions = shard.tick();
			var rx = receptions.stream().filter(r -> r.receiverId().equals(RX)).findFirst().orElse(null);
			if (rx == null) continue;
			double[] frame48 = rx.audio();
			if (!downlinkToHamradio) {
				for (double s : frame48) out.add(s);
			} else {
				double[] pcm16 = AudioResampler.linear(frame48, 800);
				ctx.pushToHamradio(pcm16, rx.bestLink() == null ? -80.0 : rx.bestLink().receivedPowerDbm());
				for (double s : ctx.drained16()) out.add(s);
			}
		}
		return out;
	}

	private static final class WithHemisphere {
		private final ComplexMixer mixer = new ComplexMixer();
		private final IfFilter filter = new IfFilter();
		private final Agc agc = new Agc(8.0, 220.0, 6.0);
		private final List<Double> pending = new ArrayList<>();

		void pushToHamradio(double[] pcm16, double signalDbm) {
			// Mirror RadioInterop -> Packets.ChannelFrame -> RadioAudio:
			// companding, mixer, IF filter, AGC. gain is normalised to <=1 as
			// RadioAudio does with inputScale when the strongest gain exceeds 1.
			float gain = (float)Math.min(1.0, dev.groundwave.audio.ChannelRules.gain(signalDbm));
			filter.band(230.0, 4100.0);
			for (int at = 0; at < pcm16.length; at += 320) {
				int count = Math.min(320, pcm16.length - at);
				double[] i = new double[count], q = new double[count];
				for (int n = 0; n < count; n++) {
					int encoded = PcmCompanding.encode((int)Math.round(Math.clamp(pcm16[at + n], -1.0, 1.0) * 32767.0));
					double decoded = PcmCompanding.decode((byte)encoded) / 32768.0;
					mixer.add(decoded, gain, 0.0, i, q, n);
				}
				for (int n = 0; n < count; n++) pending.add(agc.apply(filter.real(i[n], q[n])));
			}
		}

		double[] drained16() {
			double[] result = new double[pending.size()];
			for (int i = 0; i < result.length; i++) result[i] = pending.get(i);
			pending.clear();
			return result;
		}
	}

	private static double[] runVoice(double[] voice48, Object ignored) {
		List<Double> values = runCommon(voice48, true);
		double[] result = new double[values.size()];
		for (int i = 0; i < result.length; i++) result[i] = values.get(i);
		return result;
	}

	private static SstvModem.Image runSstv(double[] sstv48) {
		int[] tick = new int[1];
		BandShard shard = newShard(tick);
		WithHemisphere receiver = new WithHemisphere();
		List<SstvModem.Image> images = new ArrayList<>();
		SstvModem.Decoder decoder = new SstvModem.Decoder(images::add);
		for (int at = 0; at < sstv48.length; at += 2400) {
			double[] chunk = new double[2400];
			System.arraycopy(sstv48, at, chunk, 0, Math.min(2400, sstv48.length - at));
			shard.updateStation(new VirtualStation(TX, "SKY", new Vector3(0, 68, 0), HZ, 5.0,
				0.0, 0.0, true, chunk, 0.0, 0.0, Modulation.FM, false));
			shard.updateStation(new VirtualStation(RX, "RX", new Vector3(1000, 68, 0), HZ, 5.0,
				0.0, 0.0, false, new double[0], 0.0, 0.0, Modulation.FM, true));
			var receptions = shard.tick();
			var rx = receptions.stream().filter(r -> r.receiverId().equals(RX)).findFirst().orElse(null);
			if (rx == null) continue;
			receiver.pushToHamradio(AudioResampler.linear(rx.audio(), 800),
				rx.bestLink() == null ? -80.0 : rx.bestLink().receivedPowerDbm());
			for (double sample : receiver.drained16()) decoder.push(sample);
		}
		return images.isEmpty() ? null : images.get(images.size() - 1);
	}

	private static double[] read48k(File file) throws Exception {
		try (AudioInputStream original = AudioSystem.getAudioInputStream(file);
			AudioInputStream converted = AudioSystem.getAudioInputStream(
				new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, 48_000.0F, 16, 1, 2, 48_000.0F, false), original)) {
			byte[] bytes = converted.readAllBytes();
			double[] result = new double[bytes.length / 2];
			for (int i = 0; i < result.length; i++) {
				result[i] = (short)((bytes[i * 2] & 0xFF) | (bytes[i * 2 + 1] << 8)) / 32768.0;
			}
			return result;
		}
	}

	private static void write16k(File file, double[] audio) throws Exception {
		byte[] bytes = new byte[audio.length * 2];
		for (int i = 0; i < audio.length; i++) {
			int value = (int)Math.round(Math.clamp(audio[i], -1.0, 1.0) * 32767.0);
			bytes[i * 2] = (byte)value;
			bytes[i * 2 + 1] = (byte)(value >> 8);
		}
		AudioFormat format = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, 16_000.0F, 16, 1, 2, 16_000.0F, false);
		try (AudioInputStream stream = new AudioInputStream(new ByteArrayInputStream(bytes), format, bytes.length / 2)) {
			AudioSystem.write(stream, AudioFileFormat.Type.WAVE, file);
		}
	}

	private static double rms(double[] x) {
		double sum = 0;
		for (double v : x) sum += v * v;
		return Math.sqrt(sum / Math.max(1, x.length));
	}

	private static double peak(double[] x) {
		double max = 0;
		for (double v : x) max = Math.max(max, Math.abs(v));
		return max;
	}

	private static int clipped(double[] x) {
		int count = 0;
		for (double v : x) if (Math.abs(v) >= 0.999) count++;
		return count;
	}

	private static double correlation(double[] a, double[] b) {
		int n = Math.min(a.length, b.length);
		int bestLag = 0;
		double best = -2.0;
		for (int lag = -1600; lag <= 1600; lag += 8) {
			int start = Math.max(0, -lag), end = Math.min(n, n - lag);
			double ab = 0, aa = 0, bb = 0;
			for (int i = start; i < end; i++) {
				double x = a[i], y = b[i + lag];
				ab += x * y; aa += x * x; bb += y * y;
			}
			double value = ab / Math.sqrt(Math.max(1e-20, aa * bb));
			if (value > best) { best = value; bestLag = lag; }
		}
		return best;
	}

	private static double envelopeCorrelation(double[] a, double[] b) {
		int n = Math.min(a.length, b.length) / 320;
		double[] ea = new double[n], eb = new double[n];
		for (int i = 0; i < n; i++) {
			double sa = 0, sb = 0;
			for (int k = 0; k < 320; k++) {
				sa += a[i * 320 + k] * a[i * 320 + k];
				sb += b[i * 320 + k] * b[i * 320 + k];
			}
			ea[i] = Math.sqrt(sa / 320.0);
			eb[i] = Math.sqrt(sb / 320.0);
		}
		return correlation(ea, eb);
	}
}

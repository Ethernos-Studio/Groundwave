# Offline audio E2E

`src/test/java/dev/groundwave/e2e/VoiceLinkE2E.java` drives the real
`BandShard`/`FmModulator`/`FmReceiver`/`AudioResampler`/`PcmCompanding`/
`ComplexMixer`/`IfFilter`/`Agc` path with a WAV file instead of Minecraft.
It is a DSP/session E2E, not a substitute for the Minecraft networking,
client screen, or real sound-device smoke test.

Run (JDK 25):

```text
java -cp build/classes/java/test;build/classes/java/main \
  dev.groundwave.e2e.VoiceLinkE2E <voice.wav> <sstv.wav> <out16k.wav>
```

Reference run with VARadio `docs_audio_q1asa-source.wav` (16 kHz input) and
Skyfield `sstv-martin1.wav`:

- voice output: 391200 samples @ 16 kHz, RMS out 0.08992, peak 0.910, no
  clipping, envelope correlation 0.9183 against the source
- SSTV: `bandshard16k_client` decoded `Martin M1 320x256`
- 2335 SSTV frames, 0 squelched/silent, average RF SNR 81.68 dB

The runner intentionally keeps the real BandShard link/noise/resample/client
filter/AGC calls so regressions such as the 2400→800 endpoint-resampler
clock jump are caught without launching two clients.

## Microphone caveat

The `VOICE_MIC_JITTER` section adds a synthetic 0/1/2-frame-per-tick delivery
pattern before `MicFramer`. It is a DSP regression stress test, not a model of
the real Java Sound capture and Minecraft packet scheduling. It did not match
the in-game microphone result; use actual client/server logs
(`RadioMic:`, `Skyfield tx`, `RadioInterop captureFrames=`) to diagnose the
real path. The in-game fix is the FIFO `MicFramer` in Skyfield; listening to
the generated WAV alone is not proof of gameplay equivalence.
